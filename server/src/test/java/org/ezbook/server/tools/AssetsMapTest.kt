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
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 资产映射：是否需要映射、卡号匹配 */
class AssetsMapTest {

    private val map = AssetsMap()

    private fun assets(vararg names: String) = names.map { n -> AssetsModel().apply { name = n } }

    @Test
    fun shouldMap_emptyNameNeverMaps() {
        assertFalse(map.shouldMap("", BillType.Expend, isTo = false))
    }

    @Test
    fun shouldMap_skipsDebtCounterpartSide() {
        // 借出/还款的目标是人，不是资产
        assertFalse(map.shouldMap("张三", BillType.ExpendLending, isTo = true))
        assertFalse(map.shouldMap("张三", BillType.ExpendRepayment, isTo = true))
        assertTrue(map.shouldMap("微信零钱", BillType.ExpendLending, isTo = false))
        // 借入/收款的来源是人
        assertFalse(map.shouldMap("李四", BillType.IncomeLending, isTo = false))
        assertFalse(map.shouldMap("李四", BillType.IncomeRepayment, isTo = false))
        assertTrue(map.shouldMap("微信零钱", BillType.IncomeRepayment, isTo = true))
    }

    @Test
    fun shouldMap_normalTypesMapBothSides() {
        assertTrue(map.shouldMap("招商银行", BillType.Transfer, isTo = true))
        assertTrue(map.shouldMap("招商银行", BillType.Transfer, isTo = false))
    }

    @Test
    fun cardNumber_uniqueMatch() {
        val list = assets("交通银行(9412)", "招商银行信用卡(1234)")
        assertEquals("交通银行(9412)", map.findByCardNumber(list, "交通银行储蓄卡*9412"))
    }

    @Test
    fun cardNumber_shortNumbersIgnored() {
        assertNull(map.findByCardNumber(assets("建行2号卡"), "建行2"))
    }

    @Test
    fun cardNumber_ambiguousReturnsNull() {
        val list = assets("工商银行(8888)", "农业银行(8888)")
        assertNull(map.findByCardNumber(list, "尾号8888"))
    }

    @Test
    fun cardNumber_bankMismatchRejected() {
        val list = assets("工商银行(8888)", "农业银行(8888)")
        assertEquals("农业银行(8888)", map.findByCardNumber(list, "农业银行尾号8888"))
        assertNull(map.findByCardNumber(assets("工商银行(8888)"), "建设银行尾号8888"))
    }
}
