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

package net.ankio.auto.ui.screen.billeditor

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.compose.foundation.layout.Box
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.testing.field
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private fun bill(t: BillType = BillType.Expend) = BillInfoModel().apply { type = t; money = 12.5; accountNameFrom = "A"; accountNameTo = "B"; cateName = "餐饮" }

class BillEditorLogicTest {
    @Test fun types() {
        val all = BillEditorFeatures()
        assertEquals(listOf(BillType.Expend, BillType.Income), BillEditorLogic.mainTypes(all.copy(assetManage = false)))
        assertEquals(listOf(BillType.ExpendReimbursement, BillType.ExpendLending, BillType.ExpendRepayment), BillEditorLogic.subTypes(BillType.Expend, all))
        assertEquals(listOf(BillType.IncomeRefund), BillEditorLogic.subTypes(BillType.Income, all.copy(reimbursement = false, debt = false)))
        assertTrue(BillEditorLogic.subTypes(BillType.Transfer, all).isEmpty())
        assertFalse(BillEditorLogic.showFee(BillType.Income, all))
        assertFalse(BillEditorLogic.showTags(BillType.IncomeLending, all))
    }

    @Test fun accounts() {
        val b = bill(BillType.IncomeLending)
        BillEditorLogic.setAccount(b, true, "X"); assertEquals("A", b.accountNameFrom)
        BillEditorLogic.setAccount(b, false, "X"); assertEquals("X", b.accountNameTo)
        BillEditorLogic.swap(b); assertEquals("X", b.accountNameFrom)
        val t = bill(BillType.Transfer).apply { rawAccountNameFrom = "raw"; rawAccountNameTo = "B" }
        assertEquals(listOf("raw" to "A"), BillEditorLogic.assetMapPairs(t))
        assertEquals(listOf("1", "2"), BillEditorLogic.chosenBills(BillInfoModel().apply { extendData = "1, 2, " }))
    }

    @Test fun autoRule() {
        assertEquals("星巴克 咖啡", BillEditorLogic.sanitizeForRule("星巴克-咖啡 ¥35.00"))
        assertNull(BillEditorLogic.autoCategoryRule(bill().apply { shopName = "123" }))
        val r = BillEditorLogic.autoCategoryRule(bill().apply { shopName = "KFC\"x"; shopItem = "鸡翅"; bookName = "默认账本" })!!
        assertEquals("if(shopName.indexOf(\"KFC\\\"x\")!==-1 && shopItem.indexOf(\"鸡翅\")!==-1){ return { book:'默认账本',category:'餐饮'} }", r.js)
        assertEquals("system", r.creator)
        assertEquals("支付宝收款", BillEditorLogic.ruleSearchKey("通知·支付宝收款 "))
    }

    @Test fun state() {
        val b = bill()
        val s = BillEditorState(b, BillEditorFeatures(), true, false)
        s.onAmount("20."); assertEquals(20.0, b.money, 0.0)
        s.onAmount("abc"); assertEquals(20.0, b.money, 0.0)
        s.onFee("-2"); assertEquals(-2.0, b.fee, 0.0)
        s.toggleSubType(BillType.ExpendLending); assertEquals(BillType.ExpendLending, b.type)
        s.toggleSubType(BillType.ExpendLending); assertEquals(BillType.Expend, b.type)
        s.setMainType(BillType.Income); assertEquals(BillType.Income, b.type)
        assertFalse(s.shouldRememberCategory())
        b.cateName = "交通"; assertTrue(s.shouldRememberCategory())
    }
}

private class FakeHost : BillEditorHost {
    val calls = mutableListOf<String>()
    override fun pickBook() { calls += "book" }
    override fun pickCategory() { calls += "category" }
    override fun pickTime() { calls += "time" }
    override fun pickTags() { calls += "tags" }
    override fun pickCurrency() { calls += "currency" }
    override fun pickAsset(first: Boolean) { calls += "asset$first" }
    override fun pickBills() { calls += "bills" }
    override fun disableRule() { calls += "disable" }
    override fun cancel() { calls += "cancel" }
    override fun confirm() { calls += "confirm" }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BillEditorScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun editFlow() {
        val b = bill().apply { ruleName = "通知·微信" }
        val s = BillEditorState(b, BillEditorFeatures(), false, false)
        val host = FakeHost()
        compose.setContent { TestTheme { BillEditor(s, host, listOf("张三", "李四")) } }
        compose.field(BillEditorTags.AMOUNT).performTextClearance()
        compose.field(BillEditorTags.AMOUNT).performTextInput("88")
        assertEquals(88.0, b.money, 0.0)
        compose.onNodeWithTag(BillEditorTags.NOT_COUNT).performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(b.hasFlag(BillInfoModel.FLAG_NOT_COUNT))
        listOf(BillEditorTags.BOOK, BillEditorTags.CATEGORY, BillEditorTags.TIME, BillEditorTags.ACCOUNT1, BillEditorTags.RULE_CLOSE, BillEditorTags.SAVE)
            .forEach { compose.onNodeWithTag(it).performSemanticsAction(SemanticsActions.OnClick) }
        b.accountNameTo = ""
        compose.onNodeWithTag(BillEditorTags.sub(BillType.ExpendLending)).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(BillType.ExpendLending, b.type)
        compose.onNodeWithTag(BillEditorTags.suggestion("李四")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("李四", b.accountNameTo)
        compose.onNodeWithTag(BillEditorTags.main(BillType.Transfer)).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        compose.onNodeWithTag(BillEditorTags.SWAP).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("李四", b.accountNameFrom)
        assertEquals(listOf("book", "category", "time", "assettrue", "disable", "confirm"), host.calls)
    }

    /** 设计稿分段控件：窄屏下各段等宽且单行（长文案省略而不换行） */
    @Test fun mainTypeChipsStaySingleLineOnNarrowWidth() {
        val s = BillEditorState(bill(), BillEditorFeatures(), false, false)
        compose.setContent { TestTheme { Box(Modifier.width(300.dp)) { BillEditor(s, FakeHost(), emptyList()) } } }
        val ref = compose.onNodeWithTag(BillEditorTags.main(BillType.Expend)).getUnclippedBoundsInRoot()
        val tr = compose.onNodeWithTag(BillEditorTags.main(BillType.Transfer)).getUnclippedBoundsInRoot()
        assertEquals(ref.height.value, tr.height.value, 0.5f)
        assertEquals(ref.width.value, tr.width.value, 1.5f)
        assertEquals(ref.top.value, tr.top.value, 0.5f)
    }
}
