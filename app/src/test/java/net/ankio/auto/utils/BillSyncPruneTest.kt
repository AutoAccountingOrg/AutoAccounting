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

package net.ankio.auto.utils

import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Test

/** 同步前按功能开关裁剪账单副本 */
class BillSyncPruneTest {

    private fun bill() = BillInfoModel(
        type = BillType.Transfer,
        money = 100.0,
        fee = 1.5,
        accountNameFrom = "交通银行",
        accountNameTo = "招商银行信用卡"
    )

    @Test
    fun allFeaturesOn_keepsEverything() {
        val synced = BillTool.prepareBillForSync(bill(), featureFee = true, featureAssetManage = true)
        assertEquals(BillType.Transfer, synced.type)
        assertEquals(1.5, synced.fee, 0.0)
        assertEquals("交通银行", synced.accountNameFrom)
        assertEquals("招商银行信用卡", synced.accountNameTo)
    }

    @Test
    fun feeOff_dropsFee() {
        val synced = BillTool.prepareBillForSync(bill(), featureFee = false, featureAssetManage = true)
        assertEquals(0.0, synced.fee, 0.0)
        assertEquals(BillType.Transfer, synced.type)
    }

    @Test
    fun assetManageOff_dropsAccountsAndDowngradesTransfer() {
        val synced = BillTool.prepareBillForSync(bill(), featureFee = true, featureAssetManage = false)
        assertEquals(BillType.Expend, synced.type)
        assertEquals("", synced.accountNameFrom)
        assertEquals("", synced.accountNameTo)
    }

    @Test
    fun assetManageOff_keepsNonTransferType() {
        val income = bill().apply { type = BillType.Income }
        val synced = BillTool.prepareBillForSync(income, featureFee = true, featureAssetManage = false)
        assertEquals(BillType.Income, synced.type)
    }

    @Test
    fun originalBillIsNotModified() {
        val original = bill()
        val synced = BillTool.prepareBillForSync(original, featureFee = false, featureAssetManage = false)
        assertNotSame(original, synced)
        assertEquals(1.5, original.fee, 0.0)
        assertEquals(BillType.Transfer, original.type)
        assertEquals("交通银行", original.accountNameFrom)
    }
}
