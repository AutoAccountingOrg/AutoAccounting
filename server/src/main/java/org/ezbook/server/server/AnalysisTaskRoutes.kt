/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-3.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package org.ezbook.server.server

import io.ktor.application.call
import io.ktor.request.receiveText
import io.ktor.response.respond
import io.ktor.routing.Route
import io.ktor.routing.post
import io.ktor.routing.route
import kotlinx.coroutines.delay
import org.ezbook.server.Server
import org.ezbook.server.ai.AiManager
import org.ezbook.server.tools.extractJsonObject
import org.ezbook.server.constant.AnalysisTaskStatus
import org.ezbook.server.db.Db
import org.ezbook.server.db.model.AnalysisTaskModel
import org.ezbook.server.models.ResultModel
import org.ezbook.server.log.ServerLog
import org.ezbook.server.tools.SettingUtils
import org.ezbook.server.tools.SummaryService
import org.ezbook.server.tools.runCatchingExceptCancel

/**
 * AI分析任务路由配置
 * 提供AI分析任务的管理功能，包括任务列表、创建、详情查看和删除
 */
fun Route.analysisTaskRoutes() {
    // 服务启动时恢复待处理任务，避免长期挂起
    resumePendingTasks()
    route("/analysis") {
        /**
         * POST /analysis/all - 获取分析任务列表（支持分页）
         * 请求参数：
         * - page: 页码（从1开始，默认为1）
         * - size: 每页大小（默认为20，最大100）
         */
        post("/all") {
            val body = call.receiveText()
            val json = if (body.isNotBlank()) {
                com.google.gson.Gson().fromJson(body, com.google.gson.JsonObject::class.java)
            } else {
                null
            }

            val page = json?.get("page")?.asInt ?: 1
            val size = json?.get("size")?.asInt ?: 20

            // 参数校验
            val validPage = maxOf(1, page)
            val validSize = minOf(100, maxOf(1, size))
            val offset = (validPage - 1) * validSize

            val dao = Db.get().analysisTaskDao()

            // 标记超时的未完成任务为失败状态
            val thirtyMinutesAgo = System.currentTimeMillis() - (30 * 60 * 1000L)
            dao.markTimeoutTasks(thirtyMinutesAgo)

            val tasks = dao.getPage(validSize, offset)
            val total = dao.getCount()

            val result = mapOf(
                "tasks" to tasks,
                "total" to total,
                "page" to validPage,
                "size" to validSize,
                "totalPages" to ((total + validSize - 1) / validSize) // 向上取整
            )

            call.respond(ResultModel.ok(result))
        }

        /**
         * POST /analysis/create - 创建新的分析任务
         */
        post("/create") {
            val body = call.receiveText()
            val json = com.google.gson.Gson().fromJson(body, com.google.gson.JsonObject::class.java)

            val title = json?.get("title")?.asString ?: ""
            val startTime = json?.get("startTime")?.asLong ?: 0
            val endTime = json?.get("endTime")?.asLong ?: 0

            // 检查重复任务
            val existingCount = Db.get().analysisTaskDao().countByTimeRange(startTime, endTime)
            if (existingCount > 0) {
                call.respond(ResultModel.error(400, "任务已存在"))
                return@post
            }

            val task = AnalysisTaskModel().apply {
                this.title = title
                this.startTime = startTime
                this.endTime = endTime
                this.status = AnalysisTaskStatus.PENDING
                this.createTime = System.currentTimeMillis()
                this.updateTime = System.currentTimeMillis()
                this.progress = 0
            }

            val taskId = Db.get().analysisTaskDao().insert(task)

            // 异步执行分析任务
            Server.withIO {
                executeTask(taskId)
            }

            call.respond(ResultModel.ok(taskId))
        }

        /**
         * POST /analysis/detail - 获取分析任务详情
         */
        post("/detail") {
            val body = call.receiveText()
            val json = com.google.gson.Gson().fromJson(body, com.google.gson.JsonObject::class.java)
            val id = json?.get("id")?.asLong ?: 0

            val task = Db.get().analysisTaskDao().getById(id)
            call.respond(
                if (task != null) ResultModel.ok(task) else ResultModel.error(
                    404,
                    "任务不存在"
                )
            )
        }

        /**
         * POST /analysis/delete - 删除分析任务
         */
        post("/delete") {
            val body = call.receiveText()
            val json = com.google.gson.Gson().fromJson(body, com.google.gson.JsonObject::class.java)
            val id = json?.get("id")?.asLong ?: 0

            Db.get().analysisTaskDao().deleteById(id)
            call.respond(ResultModel.ok("删除成功"))
        }

        /**
         * POST /analysis/clear - 删除所有分析任务
         */
        post("/clear") {
            Db.get().analysisTaskDao().deleteAll()
            call.respond(ResultModel.ok("已清空所有任务"))
        }
    }
}

/**
 * 执行分析任务
 */
private suspend fun executeTask(taskId: Long) {
    val dao = Db.get().analysisTaskDao()

    runCatchingExceptCancel {
        ServerLog.d("AI analysis task started: id=$taskId")
        val task = dao.getById(taskId) ?: return

        // AI功能总开关或AI月度摘要关闭时，直接标记失败并返回

        if (!SettingUtils.featureAiAvailable() || !SettingUtils.aiMonthlySummary()) {
            val message = "AI功能未启用"
            dao.updateStatus(taskId, AnalysisTaskStatus.FAILED)
            dao.update(task.apply {
                errorMessage = message
                updateTime = System.currentTimeMillis()
            })
            ServerLog.d("AI analysis task skipped: id=$taskId, reason=$message")
            return
        }

        // 更新状态为处理中
        dao.updateStatus(taskId, AnalysisTaskStatus.PROCESSING)
        dao.updateProgress(taskId, 10)
        ServerLog.d("AI analysis task processing: id=$taskId")

        // 获取账单摘要、样本与结构化数据，减少AI解析歧义
        val dataSummary = SummaryService.generateSummary(task.startTime, task.endTime, task.title)
        ServerLog.d("AI analysis summary generated: id=$taskId")

        if (dataSummary.isEmpty()) {
            error("AI分析失败: 收支数据为空")
        }

        dao.updateProgress(taskId, 30)

        // 构建AI分析请求，并明确字段范围避免模型臆造
        val userInput = """
请严格基于以下结构化数据（JSON）与账单样本生成财务分析报告：

时间范围：${task.title}（${fmtDay(task.startTime)} 至 ${fmtDay(task.endTime)}）
措辞要求：所有文案都用“${task.title}”或“本期”指代该时间范围，禁止使用“本月”“本周”“今年”等与所选范围不一致的说法。
输出要求：只输出一个合法 JSON 对象，不要代码块、不要解释。

结构化数据JSON：
$dataSummary

            """.trimIndent()

        dao.updateProgress(taskId, 50)

        // 调用AI生成分析报告
        var aiResult = AiManager.getInstance().request(SettingUtils.aiSummaryPrompt(), userInput)
        ServerLog.d("AI response received: id=$taskId, success=${aiResult.isSuccess}")
        // 结果不是合法 JSON 时重试一次（本地/小模型偶发括号缺失）
        if (aiResult.isSuccess && extractJsonObject(aiResult.getOrNull()) == null && looksLikeJson(aiResult.getOrNull())) {
            ServerLog.w("AI analysis result is not valid JSON, retry once: id=$taskId")
            aiResult = AiManager.getInstance().request(SettingUtils.aiSummaryPrompt(), userInput)
        }

        if (aiResult.isSuccess) {
            val analysisContent = aiResult.getOrNull()?.let { extractJsonObject(it) ?: it }
            if (analysisContent != null) {
                // 转换为HTML格式
                val htmlContent = analysisContent

                dao.updateProgress(taskId, 90)

                // 保存结果
                dao.update(task.apply {
                    resultHtml = htmlContent
                    status = AnalysisTaskStatus.COMPLETED
                    progress = 100
                    updateTime = System.currentTimeMillis()
                })

                ServerLog.d("AI analysis task finished: id=$taskId")
            } else {
                error("AI返回内容为空")
            }
        } else {
            error("AI分析失败: ${aiResult.exceptionOrNull()?.message}")
        }

    }.onFailure { e ->
        ServerLog.e("AI analysis task failed: id=$taskId", e)
        dao.updateStatus(taskId, AnalysisTaskStatus.FAILED)
        val task = dao.getById(taskId)
        if (task != null) {
            dao.update(task.apply {
                errorMessage = e.message ?: "未知错误"
                updateTime = System.currentTimeMillis()
            })
        }
    }
}

/**
 * 恢复所有待处理任务（用于服务重启后的补偿执行）。
 */
private fun resumePendingTasks() {
    Server.withIO {
        delay(3000)
        val dao = Db.get().analysisTaskDao()
        val pendingTasks = dao.getByStatus(AnalysisTaskStatus.PENDING)
        ServerLog.d("Check pending tasks to resume: count=${pendingTasks.size}")
        if (pendingTasks.isEmpty()) return@withIO
        pendingTasks.forEach { task ->
            ServerLog.d("Resume pending task: id=${task.id}")
            executeTask(task.id)
        }
    }
}

private fun fmtDay(t: Long): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.CHINA).format(java.util.Date(t))

/** 输出看起来是 JSON（而非旧版 HTML 报告）时才需要校验/重试 */
internal fun looksLikeJson(s: String?): Boolean = s?.contains('{') == true && !s.trimStart().startsWith("<")
