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

import org.ezbook.server.db.Db
import org.ezbook.server.db.model.BillInfoModel
import org.ezbook.server.log.ServerLog

/**
 * 重复账单检测器
 *
 * 职责：识别并合并重复账单（同一笔交易的不同通知源）
 *
 * 重复账单的定义：同一笔交易通过不同渠道产生的多条记录
 */
object DuplicateDetector {

    /**
     * 检测重复账单
     *
     * @param billInfoModel 当前账单
     * @return 匹配到的重复账单（父账单），如果没有匹配则返回null
     */
    suspend fun detect(billInfoModel: BillInfoModel): BillInfoModel? {
        ServerLog.d("去重：开始，bill=${billInfoModel}")

        // 检查是否启用自动去重
        if (!SettingUtils.autoGroup()) {
            ServerLog.d("去重：未启用，跳过")
            return null
        }

        // 查找可能重复的账单
        val potentialDuplicates = findPotentialDuplicates(billInfoModel)
        ServerLog.d("去重：候选数量=${potentialDuplicates.size}")

        // 查找并处理重复账单
        return potentialDuplicates
            .find { bill ->
                bill.id != billInfoModel.id && isDuplicate(billInfoModel, bill)
            }
            ?.also { parentBill ->
                ServerLog.d("去重：命中父账单 parentId=${parentBill.id}, currentId=${billInfoModel.id}")
                process(parentBill, billInfoModel)
            }
    }

    /**
     * 查找指定时间范围和金额的潜在重复账单
     */
    private suspend fun findPotentialDuplicates(bill: BillInfoModel): List<BillInfoModel> {
        // 从设置中读取时间阈值（秒），转换为毫秒
        val timeThresholdSeconds = SettingUtils.autoGroupTimeThreshold()
        val timeWindowMillis = timeThresholdSeconds * 1000L

        val startTime = bill.time - timeWindowMillis
        val endTime = bill.time + timeWindowMillis

        ServerLog.d("去重：候选查询 id=${bill.id}, 金额=${bill.money}, 时间窗口=${timeThresholdSeconds}秒, 时间范围=$startTime-$endTime")
        return Db.get().billInfoDao().query(bill.money, startTime, endTime, bill.type)
    }

    /**
     * 判断两个账单是否重复
     *
     * 判断规则：
     * 1. 时间完全相同 → 一定是重复（用户重复识别同一条通知/短信）
     * 2. 双方都是AI生成 → 不是重复（AI识别不稳定，易误判）
     * 3. 规则相同且渠道相同 → 不是重复（场景：用户多次转账给同一个人）
     * 4. 规则相同但渠道不同 → 可能是重复（同一笔交易的不同通知源）
     *
     * @param bill1 账单1
     * @param bill2 账单2
     * @return true 表示是重复账单，false 表示不是重复账单
     */
    internal fun isDuplicate(bill1: BillInfoModel, bill2: BillInfoModel): Boolean {
        ServerLog.d("重复判断开始：b1(${bill1}), b2(${bill2})")

        // 规则1：时间完全相同 → 一定是重复
        if (bill1.time == bill2.time && sharesChannel(bill1.channel, bill2.channel)) {
            // 同渠道同时间：短信/通知时间常仅精确到分钟，入口已按事件身份去掉真实重复投递，
            // 这里仅在商户与账户等附加信号都一致时才合并；信号不足视为「不确定」，不合并。
            val sure = hasMerchant(bill1) && hasMerchant(bill2) && sameMerchant(bill1, bill2) &&
                    compatibleAccount(bill1.accountNameFrom, bill2.accountNameFrom)
            ServerLog.d("重复判断：同渠道同时间 -> ${if (sure) "重复" else "信号不足/不一致，非重复"}")
            return sure
        }
        if (bill1.time == bill2.time) {
            ServerLog.d("重复判断：时间完全相同 -> 重复")
            return true
        }

        // 规则2：如果两个都是AI生成，不做去重（AI识别不稳定，易误判）
        if (bill1.generateByAi() && bill2.generateByAi()) {
            ServerLog.d("重复判断：双方都是AI生成 -> 非重复")
            return false
        }

        // 规则3：规则相同 && 渠道相同 → 一定不是重复（场景：用户多次转账给同一个人）
        if (sharesChannel(bill1.channel, bill2.channel)) {
            ServerLog.d("重复判断：规则相同且渠道相同(${bill1.channel}) -> 非重复")
            return false
        }

        // 规则4：规则相同但渠道不同 → 可能是重复（同一笔交易的不同通知源）
        // 例如：微信支付通知 + 银行卡扣款通知
        ServerLog.d("重复判断：规则相同(${bill1.ruleName})但渠道不同 -> 可能重复")
        return true
    }

    /**
     * 商户信息是否兼容：任一方没有商户信息时视为兼容；
     * 否则一方的商户/商品片段需全部出现在另一方中（父账单合并后会拼接多个来源）。
     * 用于区分「同渠道、同一分钟、同金额」的两笔不同交易（短信时间仅精确到分钟）。
     */
    internal fun sameMerchant(a: BillInfoModel, b: BillInfoModel): Boolean {
        fun parts(x: BillInfoModel) = listOf(x.shopName, x.shopItem)
            .flatMap { it.split(Regex("\\s+")) }.filter { it.isNotEmpty() }
        val pa = parts(a)
        val pb = parts(b)
        if (pa.isEmpty() || pb.isEmpty()) return true
        val ta = pa.joinToString(" ")
        val tb = pb.joinToString(" ")
        return pa.all { tb.contains(it) } || pb.all { ta.contains(it) }
    }

    private fun hasMerchant(b: BillInfoModel) = b.shopName.isNotBlank() || b.shopItem.isNotBlank()

    /** 账户兼容：任一为空视为兼容；卡尾号（括号内数字）不同则不兼容 */
    internal fun compatibleAccount(a: String, b: String): Boolean {
        if (a.isBlank() || b.isBlank()) return true
        val tail = Regex("(\\d{3,4})\\)?\\s*$")
        val ta = tail.find(a)?.groupValues?.get(1)
        val tb = tail.find(b)?.groupValues?.get(1)
        return ta == null || tb == null || ta == tb
    }

    /**
     * 渠道是否相同：父账单合并后渠道会拼接为「A B」，需按空白拆分逐个比较，
     * 否则同渠道的第二笔真实交易会因字符串不相等被误判为重复。
     */
    internal fun sharesChannel(a: String, b: String): Boolean {
        val ta = a.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()
        val tb = b.split(Regex("\\s+")).filter { it.isNotEmpty() }.toSet()
        return ta.isNotEmpty() && ta.any { it in tb }
    }

    /**
     * 处理重复账单
     *
     * 职责：标记去重关系、合并基础数据、持久化
     * 不负责：分类决策（返回后由 BillService 统一处理）
     */
    private suspend fun process(
        parentBill: BillInfoModel,
        currentBill: BillInfoModel
    ) {
        ServerLog.d("去重：合并 parentId=${parentBill.id}, currentId=${currentBill.id}")

        // 设置去重关系
        currentBill.groupId = parentBill.id

        // 合并账单基础数据（不含分类）
        BillMerger.mergeBillData(currentBill, parentBill)

        // 更新数据库
        BillMerger.saveBillGroup(currentBill, parentBill)



        ServerLog.d("去重：合并完成，父账单 $parentBill , 子账单 $currentBill")
    }
}

