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

import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 去重判断规则 */
class DuplicateDetectorTest {

    @Test
    fun sameTime_isAlwaysDuplicate() {
        val a = BillInfoModel(time = 1000, channel = "微信", ruleName = "AI生成")
        val b = BillInfoModel(time = 1000, channel = "微信", ruleName = "AI生成")
        assertTrue(DuplicateDetector.isDuplicate(a, b))
    }

    @Test
    fun bothGeneratedByAi_isNotDuplicate() {
        val a = BillInfoModel(time = 1000, channel = "微信", ruleName = "AI生成")
        val b = BillInfoModel(time = 2000, channel = "招行", ruleName = "AI生成")
        assertFalse(DuplicateDetector.isDuplicate(a, b))
    }

    @Test
    fun sameNonEmptyChannel_isNotDuplicate() {
        // 用户多次给同一个人转账
        val a = BillInfoModel(time = 1000, channel = "微信转账")
        val b = BillInfoModel(time = 5000, channel = "微信转账")
        assertFalse(DuplicateDetector.isDuplicate(a, b))
    }

    @Test
    fun differentChannel_isDuplicate() {
        // 微信支付通知 + 银行卡动账通知
        val a = BillInfoModel(time = 1000, channel = "微信支付")
        val b = BillInfoModel(time = 3000, channel = "招商银行")
        assertTrue(DuplicateDetector.isDuplicate(a, b))
    }

    @Test
    fun bothEmptyChannel_isDuplicate() {
        assertTrue(DuplicateDetector.isDuplicate(BillInfoModel(time = 1), BillInfoModel(time = 2)))
    }

    @Test
    fun sameChannelAsMergedParent_isNotDuplicate() {
        // 父账单已合并「微信支付 + 招商银行」，同渠道第二笔真实交易不应再并入
        val parent = BillInfoModel(time = 1000, channel = "微信支付 招商银行")
        assertFalse(DuplicateDetector.isDuplicate(BillInfoModel(time = 4000, channel = "招商银行"), parent))
        assertFalse(DuplicateDetector.isDuplicate(BillInfoModel(time = 4000, channel = "微信支付"), parent))
        assertTrue(DuplicateDetector.isDuplicate(BillInfoModel(time = 4000, channel = "支付宝"), parent))
    }

    @Test
    fun sharesChannel_tokens() {
        assertTrue(DuplicateDetector.sharesChannel("A", "A"))
        assertFalse(DuplicateDetector.sharesChannel("", ""))
        assertFalse(DuplicateDetector.sharesChannel("A", "AB"))
    }

    @Test
    fun sameMinuteSameChannel_differentMerchant_isNotDuplicate() {
        // 两条不同的银行短信：同一分钟、同金额、商户不同
        val parent = BillInfoModel(time = 60_000, channel = "工商银行[支出]", shopName = "财付通", shopItem = "美团")
        val other = BillInfoModel(time = 60_000, channel = "工商银行[支出]", shopName = "支付宝", shopItem = "滴滴出行")
        assertFalse(DuplicateDetector.isDuplicate(other, parent))
    }

    @Test
    fun sameMinuteSameChannel_sameMerchant_isDuplicate() {
        // 同一条短信重复送达
        val parent = BillInfoModel(time = 60_000, channel = "工商银行[支出]", shopName = "财付通 支付宝", shopItem = "美团")
        val repeat = BillInfoModel(time = 60_000, channel = "工商银行[支出]", shopName = "财付通", shopItem = "美团")
        assertTrue(DuplicateDetector.isDuplicate(repeat, parent))
        // 无商户信息时保持原行为
        assertTrue(DuplicateDetector.isDuplicate(BillInfoModel(time = 5, channel = "A"), BillInfoModel(time = 5, channel = "A", shopName = "x")))
    }

    @Test
    fun sameTimeDifferentChannel_isDuplicateEvenIfMerchantDiffers() {
        val a = BillInfoModel(time = 60_000, channel = "微信", shopName = "财付通")
        val b = BillInfoModel(time = 60_000, channel = "工商银行", shopName = "星巴克")
        assertTrue(DuplicateDetector.isDuplicate(a, b))
    }
}
