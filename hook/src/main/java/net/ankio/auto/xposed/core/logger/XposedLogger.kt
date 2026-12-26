/*
 * Copyright (C) 2024 ankio(ankio@ankio.net)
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
 *   limitations under the License.
 */

package net.ankio.auto.xposed.core.logger

import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ObsoleteCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.actor
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import net.ankio.auto.hook.BuildConfig
import net.ankio.auto.http.api.LogAPI
import net.ankio.auto.xposed.core.utils.remoteSetting
import net.ankio.xposed.lib.log.Logger
import org.ezbook.server.constant.LogLevel
import org.ezbook.server.constant.Setting
import org.ezbook.server.db.model.LogModel
import org.ezbook.server.log.BaseLogger

/**
 * Xposed日志工具
 *
 */
object XposedLogger : BaseLogger() {
    var app = "unknown"

    /** 接收 `:xposed` 库的日志；两边的 `e(msg, tr)` 默认参数冲突，不能直接让本类实现 [Logger] */
    val libLogger = object : Logger {
        override fun d(msg: String) = this@XposedLogger.d(msg, null)
        override fun i(msg: String) = this@XposedLogger.i(msg, null)
        override fun w(msg: String) = this@XposedLogger.w(msg, null)
        override fun e(msg: String, tr: Throwable?) = this@XposedLogger.e(msg, tr)
    }

    private val scope = CoroutineScope(SupervisorJob())

    @OptIn(ObsoleteCoroutinesApi::class)
    private val actor = scope.actor<LogModel>(Dispatchers.IO) {
        for (log in channel) {
            try {
                LogAPI.add(log)
            } catch (e: Exception) {
                if (BuildConfig.DEBUG) {
                    Log.e("Logger", "Send log to server error", e)
                }
            }
        }
    }


    override fun logcatFormater(
        priority: LogLevel,
        file: String,
        line: Int,
        msg: String,
        tr: Throwable?
    ): String {
        var prefix = "[ Auto:Hook ][ $app ]"
        if (line != -1) prefix = "$prefix($file:$line)"
        return "$prefix $msg\n${tr?.stackTrace?.joinToString("\n") ?: ""}".trimEnd()
    }

    override fun logModelFormater(
        priority: LogLevel, className: String, file: String, line: Int, msg: String, tr: Throwable?
    ): LogModel = LogModel(
        level = priority,
        app = this@XposedLogger.app,
        // location 统一为 "类名(File.kt:行号)"
        location = className + if (line != -1) "($file:$line)" else "",
        message = "$msg\n${tr?.stackTrace?.joinToString("\n") ?: ""}".trimEnd()
    )

    override fun onLogModel(model: LogModel) {
        scope.launch { actor.send(model) }
    }

    // 服务未启动或被拦截时按调试模式处理，用户才能靠 Xposed 日志反馈问题
    override fun isDebugMode(): Boolean = runBlocking {
        remoteSetting(Setting.DEBUG_MODE, "true").toBoolean()
    }

    // 库的日志要多经过 Logger.Companion 和 libLogger 两层转发，它们不是真正的调用方
    override fun isLoggerFrame(className: String): Boolean =
        super.isLoggerFrame(className) ||
                Logger::class.java.isAssignableFrom(Class.forName(className))
}