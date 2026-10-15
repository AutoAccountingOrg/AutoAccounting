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
}
