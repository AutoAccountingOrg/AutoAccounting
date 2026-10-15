/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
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

import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.AssetsModel
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Test

/** 账单合并：账户选择、账户位置、商户/商品/渠道合并 */
class BillMergerTest {

    private val known = listOf("交通银行（工资）", "招商银行信用卡", "支付宝余额", "微信零钱")
        .map { name -> AssetsModel().apply { this.name = name } }

    private fun select(source: String, target: String) =
        BillMerger.selectBetterAccount(source, target, known)

    @Test
    fun selectBetterAccount_emptySideFallsBackToOther() {
        assertEquals("微信零钱", select("", "微信零钱"))
        assertEquals("微信零钱", select("微信零钱", ""))
    }

    @Test
    fun selectBetterAccount_knownAssetBeatsUnknown() {
        // 通用名"银行卡"不应覆盖已知资产
        assertEquals("交通银行（工资）", select("银行卡", "交通银行（工资）"))
        assertEquals("交通银行（工资）", select("交通银行（工资）", "银行卡"))
    }

    @Test
    fun selectBetterAccount_longerNameWinsWhenKnownStateEqual() {
        assertEquals("交通银行储蓄卡(9412)", select("交通银行储蓄卡(9412)", "交通银行"))
        assertEquals("交通银行储蓄卡(9412)", select("交通银行", "交通银行储蓄卡(9412)"))
    }

    @Test
    fun selectBetterAccount_sameLengthKeepsTarget() {
        assertEquals("工商银行", select("建设银行", "工商银行"))
    }

    @Test
    fun mergeAccountInfo_nonTransferMovesToIntoFrom() {
        val source = BillInfoModel(type = BillType.Expend, accountNameTo = "微信零钱")
        val target = BillInfoModel(type = BillType.Expend)
        BillMerger.mergeAccountInfo(source, target, known)
        assertEquals("微信零钱", target.accountNameFrom)
        assertEquals("", target.accountNameTo)
    }

    @Test
    fun mergeAccountInfo_transferKeepsBothSides() {
        val source = BillInfoModel(type = BillType.Expend, accountNameFrom = "交通银行（工资）")
        val target = BillInfoModel(type = BillType.Transfer, accountNameTo = "招商银行信用卡")
        BillMerger.mergeAccountInfo(source, target, known)
        assertEquals("交通银行（工资）", target.accountNameFrom)
        assertEquals("招商银行信用卡", target.accountNameTo)
    }

    @Test
    fun mergeShopInfo_concatenatesDistinctAndSkipsContained() {
        val target = BillInfoModel(shopName = "美团", shopItem = "外卖订单")
        BillMerger.mergeShopInfo(BillInfoModel(shopName = "美团", shopItem = "外卖"), target)
        assertEquals("美团", target.shopName)
        assertEquals("外卖订单", target.shopItem)

        BillMerger.mergeShopInfo(BillInfoModel(shopName = "肯德基", shopItem = "汉堡"), target)
        assertEquals("美团 肯德基", target.shopName)
        assertEquals("外卖订单 汉堡", target.shopItem)
    }

    @Test
    fun mergeShopInfo_emptyItemFallsBackToExtendData() {
        val target = BillInfoModel(shopItem = "", extendData = "订单号 123")
        BillMerger.mergeShopInfo(BillInfoModel(), target)
        assertEquals("订单号 123", target.shopItem)
    }

    @Test
    fun mergeChannelInfo_mergesRuleNameToo() {
        val target = BillInfoModel(channel = "微信", ruleName = "微信支付")
        BillMerger.mergeChannelInfo(BillInfoModel(channel = "招商银行", ruleName = "招行动账"), target)
        assertEquals("微信 招商银行", target.channel)
        assertEquals("微信支付 招行动账", target.ruleName)
    }

    @Test
    fun normalizeName_removesOnlyAdjacentDuplicates() {
        assertEquals("京东自营旗舰店", BillMerger.normalizeName("京东自营京东自营旗舰店"))
        assertEquals("苹果旗舰店", BillMerger.normalizeName("苹果苹果旗舰店旗舰店"))
        val trip = "地铁-固戍-2026-03-06 09:01:33-高新园-2026-03-06 09:34:31"
        assertEquals(trip, BillMerger.normalizeName(trip))
    }
}
