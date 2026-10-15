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

/**
 * 转账 / 信用卡还款识别：账户位置规范化 + 合并后的账户方向。
 * 场景与 test/src/main/resources/test_data_transfer.json 一致：交行储蓄卡还招行信用卡。
 */
class TransferRecognizerTest {

    @Test
    fun normalize_incomeMovesFromToTo() {
        val bill = BillInfoModel(type = BillType.Income, accountNameFrom = "招商银行信用卡")
        TransferRecognizer.normalizeAccountPosition(bill)
        assertEquals("", bill.accountNameFrom)
        assertEquals("招商银行信用卡", bill.accountNameTo)
    }

    @Test
    fun normalize_incomeWithExistingToUnchanged() {
        val bill = BillInfoModel(type = BillType.Income, accountNameFrom = "A", accountNameTo = "B")
        TransferRecognizer.normalizeAccountPosition(bill)
        assertEquals("A", bill.accountNameFrom)
        assertEquals("B", bill.accountNameTo)
    }

    @Test
    fun normalize_expendUnchanged() {
        val bill = BillInfoModel(type = BillType.Expend, accountNameFrom = "交通银行")
        TransferRecognizer.normalizeAccountPosition(bill)
        assertEquals("交通银行", bill.accountNameFrom)
        assertEquals("", bill.accountNameTo)
    }

    @Test
    fun repayment_expendPlusIncomeBecomesDirectionalTransfer() {
        val known = listOf(AssetsModel().apply { name = "交通银行（工资）" })
        val expend = BillInfoModel(id = 1, type = BillType.Expend, money = 3895.55, accountNameFrom = "交通银行（工资）")
        val income = BillInfoModel(id = 2, type = BillType.Income, money = 3895.55, accountNameFrom = "招商银行信用卡")

        // 复现 TransferRecognizer.process 的纯逻辑部分（不落库）
        TransferRecognizer.normalizeAccountPosition(expend)
        TransferRecognizer.normalizeAccountPosition(income)
        income.type = BillType.Transfer
        BillMerger.mergeAccountInfo(expend, income, known)

        assertEquals(BillType.Transfer, income.type)
        assertEquals("交通银行（工资）", income.accountNameFrom)
        assertEquals("招商银行信用卡", income.accountNameTo)
    }
}
