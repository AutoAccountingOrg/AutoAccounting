/*
 * Copyright (C) 2023 ankio(ankio@ankio.net)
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

package org.ezbook.server.tools

import android.content.Context
import org.ezbook.server.constant.BillType
import org.ezbook.server.constant.BillState
import org.ezbook.server.db.Db
import org.ezbook.server.db.model.AssetsModel
import org.ezbook.server.db.model.BillInfoModel
import org.ezbook.server.log.ServerLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 账单合并器
 *
 * 职责：
 * 1. 合并账单数据（账户、商户等信息）
 * 2. 生成账单备注
 * 3. 管理账单分组关系
 */
object BillMerger {

    /**
     * 合并账单数据
     *
     * 职责：仅合并账户、商户等基础数据
     * 不负责：分类决策、备注生成（这些由 BillService 统一处理）
     */
    suspend fun mergeBillData(sourceBill: BillInfoModel, targetBill: BillInfoModel) =
        mergeBillData(sourceBill, targetBill, getKnownAssets())

    internal fun mergeBillData(
        sourceBill: BillInfoModel,
        targetBill: BillInfoModel,
        knownAssets: List<AssetsModel>
    ) {
        if (isUserLocked(targetBill)) {
            // 父账单已被用户保存/已同步：不覆盖用户字段，仅补全空字段，渠道等元数据照常合并
            fillEmptyFields(sourceBill, targetBill)
        } else {
            mergeAccountInfo(sourceBill, targetBill, knownAssets)
            mergeShopInfo(sourceBill, targetBill)
        }
        mergeChannelInfo(sourceBill, targetBill)
    }

    /** 用户已编辑（Edited）或已同步（Synced）的账单视为锁定，合并不得覆盖其字段 */
    fun isUserLocked(bill: BillInfoModel) = bill.state != BillState.Wait2Edit

    internal fun fillEmptyFields(source: BillInfoModel, target: BillInfoModel) {
        if (target.accountNameFrom.isEmpty()) target.accountNameFrom = source.accountNameFrom
        if (target.accountNameTo.isEmpty()) target.accountNameTo = source.accountNameTo
        if (target.shopName.isEmpty()) target.shopName = source.shopName
        if (target.shopItem.isEmpty()) target.shopItem = source.shopItem
        if (!target.hasValidCategory() && source.hasValidCategory()) target.cateName = source.cateName
        if (target.remark.isEmpty()) target.remark = source.remark
    }

    /**
     * 合并账户信息
     *
     * 合并规则：
     * 1. AI产生的账单直接忽略（不参与合并）
     * 2. 同位置的资产优先选择在已知资产里面的
     * 3. 通用名称（如"银行卡"）不应覆盖具体名称（如"交通银行（工资）"）
     * 4. 选择名字更长（更具体）的资产
     * 5. 非转账账单：如果 accountNameFrom 为空但 accountNameTo 有值，移到 accountNameFrom
     */
    suspend fun mergeAccountInfo(source: BillInfoModel, target: BillInfoModel) {
        mergeAccountInfo(source, target, getKnownAssets())
    }

    /** [mergeAccountInfo] 的纯函数版本，已知资产由调用方提供（便于单元测试） */
    internal fun mergeAccountInfo(
        source: BillInfoModel,
        target: BillInfoModel,
        knownAssets: List<AssetsModel>
    ) {
        // 检查父账单或子账单任一是转账类型
        val isTransfer = source.type == BillType.Transfer || target.type == BillType.Transfer

        // 合并转出账户：只要任一方有值就尝试选择更好的
        if (source.accountNameFrom.isNotEmpty() || target.accountNameFrom.isNotEmpty()) {
            target.accountNameFrom = selectBetterAccount(
                source.accountNameFrom,
                target.accountNameFrom,
                knownAssets
            )
        }

        // 合并转入账户：只要任一方有值就尝试选择更好的
        if (source.accountNameTo.isNotEmpty() || target.accountNameTo.isNotEmpty()) {
            target.accountNameTo = selectBetterAccount(
                source.accountNameTo,
                target.accountNameTo,
                knownAssets
            )
        }

        // 非转账账单：如果 accountNameFrom 为空但 accountNameTo 有值，移到 accountNameFrom
        if (!isTransfer && target.accountNameFrom.isEmpty() && target.accountNameTo.isNotEmpty()) {
            target.accountNameFrom = target.accountNameTo
            target.accountNameTo = ""
        }
    }

    /**
     * 获取已知资产列表（缓存）
     */
    private var cachedAssets: List<AssetsModel>? = null

    private suspend fun getKnownAssets(): List<AssetsModel> {
        if (cachedAssets == null) {
            cachedAssets = Db.get().assetsDao().load()
        }
        return cachedAssets ?: emptyList()
    }

    /**
     * 选择更好的资产名称
     *
     * 核心规则：三层优先级
     * 1. 在资产列表中的 > 不在列表的
     * 2. 名字长的（更具体）> 名字短的（更模糊）
     * 3. 原值（target）> 新值（source）
     */
    private val creditInstruments = listOf("花呗", "白条", "月付", "信用卡", "信用购", "先用后付", "分付")
    private val specificFunds = listOf("余额宝", "零钱通", "零钱", "余额", "储蓄卡", "借记卡")
    private val cardTail = Regex("[(（]\\d{3,4}[)）]")

    /**
     * 支付工具优先级：
     * 3 = 信用支付工具（花呗/白条/月付/信用卡…），实际扣款工具最明确；
     * 2 = 具体资金来源（带卡尾号的银行卡、余额宝、零钱等）；
     * 1 = 通用钱包或未知名称（支付宝、微信支付、财付通、仅银行名…）。
     */
    internal fun instrumentRank(name: String): Int = when {
        name.isBlank() -> 0
        creditInstruments.any { name.contains(it) } -> 3
        cardTail.containsMatchIn(name) || specificFunds.any { name.contains(it) } -> 2
        else -> 1
    }

    internal fun selectBetterAccount(
        source: String,
        target: String,
        knownAssets: List<AssetsModel>
    ): String {
        if (source.isEmpty()) return target
        if (target.isEmpty()) return source

        val sourceKnown = knownAssets.any { it.name == source }
        val targetKnown = knownAssets.any { it.name == target }

        val decision = when {
            // 第一层：资产列表优先
            sourceKnown && !targetKnown -> source
            !sourceKnown && targetKnown -> target
            // 第二层：按支付工具优先级（信用支付 > 具体资金来源 > 通用钱包/未知）
            instrumentRank(source) > instrumentRank(target) -> source
            instrumentRank(source) < instrumentRank(target) -> target
            // 第三层：同级时保留父账单原值
            else -> target
        }

        // 记录决策路径，方便现场取证
        ServerLog.d(
            "Account merge choice: src='$source'(known=$sourceKnown,len=${source.length}), " +
                    "tgt='$target'(known=$targetKnown,len=${target.length}), " +
                    "choose='$decision'"
        )

        return decision
    }

    /**
     * 合并渠道字段（多渠道去重时用）。
     *
     * 同一笔交易的多条通知渠道不同（如微信 + 银行卡动账），拼接后分类规则可通过 [window.channel] 看到完整来源，
     * 便于按渠道关键词匹配；语义与 [mergeStringField] 一致。
     */
    fun mergeChannelInfo(source: BillInfoModel, target: BillInfoModel) {
        target.channel = mergeStringField(target.channel, source.channel)
        target.ruleName = mergeStringField(target.ruleName, source.ruleName)
    }

    /**
     * 合并商户和商品信息
     */
    fun mergeShopInfo(source: BillInfoModel, target: BillInfoModel) {
        // 合并商户信息
        target.shopName = mergeStringField(target.shopName, source.shopName)

        // 合并商品信息
        target.shopItem = when {
            target.shopItem.isEmpty() && source.shopItem.isNotEmpty() -> source.shopItem
            target.shopItem.isEmpty() -> target.extendData
            source.shopItem.isEmpty() -> target.shopItem
            target.shopItem.contains(source.shopItem) -> target.shopItem
            else -> "${target.shopItem} ${source.shopItem}".trim()
        }
    }

    /**
     * 合并字符串字段的通用方法
     */
    private fun mergeStringField(target: String, source: String): String {
        return when {
            target.isEmpty() -> source
            source.isEmpty() -> target
            target.contains(source) -> target
            else -> "$target $source".trim()
        }
    }

    /**
     * 保存账单分组到数据库（父子账单均已写入合并后的字段）。
     */
    suspend fun saveBillGroup(currentBill: BillInfoModel, parentBill: BillInfoModel) {
        ServerLog.d("Save bill group: parent=${parentBill.id}, child=${currentBill.id}, groupId=${currentBill.groupId}")
        ServerLog.d("Parent bill merged: accountFrom=${parentBill.accountNameFrom}, accountTo=${parentBill.accountNameTo}, shop=${parentBill.shopName}")
        Db.get().billInfoDao().run {
            update(parentBill)
            update(currentBill)
        }
        ServerLog.d("Bill group saved")
    }

    /**
     * 获取备注
     *
     * @param billInfoModel 账单信息
     * @param context 上下文
     * @return 格式化后的备注字符串
     */
    suspend fun getRemark(billInfoModel: BillInfoModel, context: Context): String {
        val template = SettingUtils.noteFormat()
        if (template.isEmpty()) return ""

        // 规范化商户和商品名称（去除重复内容）
        val normalizedShopName = normalizeName(billInfoModel.shopName).trim()
        val normalizedShopItem = normalizeName(billInfoModel.shopItem).trim()
        val (shopName, shopItem) = deduplicateRemarkFields(normalizedShopName, normalizedShopItem)

        // 替换占位符
        return template
            // 基础信息
            .replace("【商户名称】", shopName)
            .replace("【商品名称】", shopItem)
            .replace("【金额】", billInfoModel.money.toString())
            .replace("【分类】", billInfoModel.cateName)
            .replace("【账本】", billInfoModel.bookName)
            .replace("【来源】", getAppName(billInfoModel.app, context))
            .replace("【原始资产】", billInfoModel.accountNameFrom)
            .replace("【目标资产】", billInfoModel.accountNameTo)
            .replace("【渠道】", billInfoModel.channel)
            // 扩展信息
            .replace("【规则名称】", billInfoModel.ruleName)
            .replace("【AI】", getAIProvider(billInfoModel))
            .replace("【货币类型】", billInfoModel.currencyCode())
            .replace("【手续费】", billInfoModel.fee.toString())
            .replace("【标签】", billInfoModel.tags)
            .replace("【交易类型】", billInfoModel.type.toChineseString())
            .replace("【时间】", formatTime(billInfoModel.time))
    }

    /**
     * 规范化名称：仅去除名称中相邻重复的子串（长度≥2），例如：
     * - "京东自营京东自营旗舰店" -> "京东自营旗舰店"
     * - "苹果苹果旗舰店旗舰店" -> "苹果旗舰店"
     *
     * 注意：这里只处理“相邻重复”，不能跨位置删除相同片段。
     * 否则像 “地铁-固戍-2026-03-06 09:01:33-高新园-2026-03-06 09:34:31”
     * 这类包含相同日期前缀的正常备注会被误删，表现为备注被截断。
     */
    internal fun normalizeName(name: String): String {
        var result = name.trim()
        if (result.isEmpty()) return result

        while (true) {
            var found = false

            // 只处理相邻重复片段，从长到短扫描，优先保留更具体的结构
            outer@ for (len in result.length / 2 downTo 2) {
                for (i in 0..result.length - len * 2) {
                    val sub = result.substring(i, i + len)
                    val nextStart = i + len
                    if (!result.startsWith(sub, nextStart)) continue

                    var duplicateEnd = nextStart
                    while (duplicateEnd + len <= result.length && result.startsWith(
                            sub,
                            duplicateEnd
                        )
                    ) {
                        duplicateEnd += len
                    }

                    val sb = StringBuilder(result)
                    sb.delete(nextStart, duplicateEnd)
                    result = sb.toString()
                    found = true
                    break@outer
                }
            }

            if (!found) break
        }

        return result
    }

    /**
     * 去除“商户名称 + 商品名称”拼接边界上的重叠前后缀，避免备注出现首尾重复。
     *
     * 例如：
     * - 商户："京东自营"，商品："京东自营旗舰店" -> Pair("京东自营", "旗舰店")
     * - 商户："苹果旗舰店"，商品："旗舰店" -> Pair("苹果旗舰店", "")
     *
     * 这里只处理“左侧后缀 == 右侧前缀”的安全重叠，不跨位置删普通重复内容。
     */
    internal fun deduplicateRemarkFields(shopName: String, shopItem: String): Pair<String, String> {
        if (shopName.isEmpty() || shopItem.isEmpty()) return shopName to shopItem

        val maxOverlap = minOf(shopName.length, shopItem.length)
        for (len in maxOverlap downTo 2) {
            val suffix = shopName.takeLast(len)
            if (shopItem.startsWith(suffix)) {
                return shopName to shopItem.removePrefix(suffix)
            }
        }

        return shopName to shopItem
    }

    /**
     * 获取应用名称
     */
    private suspend fun getAppName(packageName: String, context: Context): String {
        return runCatchingExceptCancel {
            val packageManager = context.packageManager
            val applicationInfo = packageManager.getApplicationInfo(packageName, 0)
            packageManager.getApplicationLabel(applicationInfo).toString()
        }.onFailure {
            ServerLog.e("Failed to get app name: ${it.message}", it)
        }.getOrDefault(packageName)
    }

    /**
     * 获取AI提供商名称
     *
     * @param billInfoModel 账单信息
     * @return AI提供商名称，如果不是AI生成则返回空字符串
     */
    private fun getAIProvider(billInfoModel: BillInfoModel): String {
        val ruleName = billInfoModel.ruleName
        // AI生成的账单格式："{提供商名称} 生成"
        return if (ruleName.endsWith(" 生成")) {
            ruleName.substringBeforeLast(" 生成")
        } else {
            ""
        }
    }

    /**
     * 格式化时间为字符串
     *
     * @param timeMillis 时间戳（毫秒）
     * @return 格式化后的时间字符串（yyyy-MM-dd HH:mm:ss）
     */
    private fun formatTime(timeMillis: Long): String {
        return try {
            val date = Date(timeMillis)
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
            sdf.format(date)
        } catch (e: Exception) {
            ServerLog.e("Failed to format time: ${e.message}", e)
            ""
        }
    }
}

