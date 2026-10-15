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

package net.ankio.auto.ui.screen.rule

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.testing.field
import org.ezbook.server.db.model.CategoryRuleModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val FMT: (Int, List<String>) -> String = { r, a -> if (a.isEmpty()) "s$r" else "$r:${a.joinToString(",")}" }

class CategoryRuleEditViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun editFlow() = runTest {
        val saved = mutableListOf<CategoryRuleModel>(); val toasts = mutableListOf<Int>(); var done = false
        val vm = CategoryRuleEditViewModel(null, { saved += it }, FMT, { toasts += it }, { done = true })
        vm.save(); assertEquals(R.string.useless_condition, toasts.last())
        assertTrue(isValidTime("9:05")); assertFalse(isValidTime("24:00"))
        vm.applyTime(null, "25:00", "1:00"); assertEquals(R.string.time_format_error, toasts.last())
        vm.applyMoney(null, "", ""); assertEquals(R.string.money_error, toasts.last())
        vm.applyMoney(null, "5", "10")
        vm.applyText(null, ConditionKind.ITEM, true, "a+")
        vm.openCondition(0)
        assertEquals(RuleEditor.Condition(ConditionKind.MONEY, 0, vm.spec.conditions[0]), vm.editor)
        vm.applyMoney(0, "5", "5")
        assertEquals("money == 5.0", vm.spec.conditions[0]["js"])
        vm.applyBillType(null, true); vm.deleteCondition(2)
        vm.toggleConnector(1); vm.setBook("B", "9"); vm.setCategory("C"); vm.setRemark(" x ")
        assertNull(vm.editor)
        vm.save(); advanceUntilIdle()
        assertEquals("if(money == 5.0 || shopItem.match(/a+/)){ return { book:'B',category:'C',remark:'x'} }", saved.single().js)
        assertTrue(done)
        val reopened = CategoryRuleEditViewModel(saved.single(), {}, FMT, {}, {})
        assertEquals("9", reopened.spec.bookId); assertEquals(2, reopened.spec.conditions.size)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CategoryRuleEditScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun addConditionsAndPick() {
        val vm = CategoryRuleEditViewModel(null, {}, FMT, {}, {})
        var picks = ""
        compose.setContent { TestTheme { CategoryRuleEditScreen(vm, {}, { picks += "b" }, { picks += "c" }) } }
        compose.onNodeWithTag(CategoryRuleEditTags.ADD).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(CategoryRuleEditTags.kind(ConditionKind.SHOP)).performSemanticsAction(SemanticsActions.OnClick)
        compose.field(CategoryRuleEditTags.FIELD1).performTextInput("KFC")
        compose.onNodeWithTag(CategoryRuleEditTags.APPLY).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals("shopName.indexOf(\"KFC\")!==-1", vm.spec.conditions.single()["js"])
        compose.onNodeWithTag(CategoryRuleEditTags.ADD).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(CategoryRuleEditTags.kind(ConditionKind.BILL_TYPE)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(CategoryRuleEditTags.INCOME).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(2, vm.spec.conditions.size)
        compose.onNodeWithTag("cond:join:1").performSemanticsAction(SemanticsActions.OnClick)
        assertFalse(vm.spec.isAnd(1))
        compose.onNodeWithTag("cond:book").performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag("cond:category").performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("bc", picks)
    }
}
