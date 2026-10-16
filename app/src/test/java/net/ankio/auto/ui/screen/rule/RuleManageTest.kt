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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.db.model.CategoryRuleModel
import org.ezbook.server.db.model.RuleModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

internal fun rule(id: Int, app: String = "a", creator: String = "user") = RuleModel().apply { this.id = id; this.app = app; this.creator = creator; name = "r$id"; type = "NOTICE" }
internal fun catRule(id: Long, el: String = "") = CategoryRuleModel().apply { this.id = id; element = el; sort = id.toInt() }

internal class FakeRuleRepo : RuleRepository {
    val rules = mutableListOf(rule(1), rule(2, "b"), rule(3, creator = "system"))
    val cats = mutableListOf(catRule(10), catRule(11), catRule(12))
    val updated = mutableListOf<RuleModel>(); val put = mutableListOf<Long>(); val removed = mutableListOf<Long>()
    override suspend fun rules(app: String, type: String, creator: String, page: Int, limit: Int, search: String) =
        if (page > 1) emptyList() else rules.filter { (app.isEmpty() || it.app == app) && (creator.isEmpty() || it.creator == creator) && it.name.contains(search) }
    override suspend fun apps() = listOf("a" to "A", "b" to "B")
    override suspend fun update(rule: RuleModel) { updated += rule }
    override suspend fun delete(id: Int) { rules.removeAll { it.id == id } }
    override suspend fun categoryRules(page: Int, limit: Int) = if (page > 1) emptyList() else cats.toList()
    override suspend fun putCategoryRule(rule: CategoryRuleModel) { put += rule.id }
    override suspend fun removeCategoryRule(id: Long) { removed += id; cats.removeAll { it.id == id } }
}

class RuleManageViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun spec() {
        val fmt: (Int, List<String>) -> String = { r, a -> "$r:${a.joinToString(",")}" }
        var s = CategoryRuleSpec.parse(null)
        assertEquals(CategoryRuleSpec.DEFAULT_BOOK, s.book)
        assertEquals(R.string.useless_condition, s.validate())
        assertNull(RuleConditions.money(0f, 0f, fmt))
        s = s.upsert(null, RuleConditions.money(10f, 0f, fmt)!!)
            .upsert(null, RuleConditions.text("shopName", false, " KFC ", "商户", fmt)!!)
            .toggleConnector(1).copy(category = "餐饮", remark = "r")
        val (js, el) = s.build()
        assertEquals("if(money > 10.0 || shopName.indexOf(\"KFC\")!==-1){ return { book:'默认账本',category:'餐饮',remark:'r'} }", js)
        val back = CategoryRuleSpec.parse(el)
        assertEquals(2, back.conditions.size); assertFalse(back.isAnd(1)); assertEquals("餐饮", back.category)
        assertEquals(1, back.remove(0).conditions.size)
        assertEquals("common.isTimeInRange('1:0','2:30',time)", RuleConditions.time("1:0", "2:30", fmt)["js"])
        assertEquals("type === 'Income'", RuleConditions.billType(true, "收入", fmt)["js"])
        assertEquals("shopItem.match(/a.b/)", RuleConditions.text("shopItem", true, "a.b", "x", fmt)!!["js"])
    }

    @Test fun description() {
        assertEquals(R.string.rule_desc_wechat_notice, ruleDescriptionRes(rule(1, "com.tencent.mm")))
        assertNull(ruleDescriptionRes(rule(1).apply { type = "DATA" }))
    }

    @Test fun dataRules() = runTest {
        val repo = FakeRuleRepo(); val toasts = mutableListOf<Int>()
        val vm = DataRulesViewModel(repo, { toasts += it }, 0)
        vm.refresh(); advanceUntilIdle()
        assertEquals("a", vm.app)
        assertEquals(listOf(1, 3), vm.list.items.map { it.id })
        vm.filterCreator("user"); advanceUntilIdle()
        assertEquals(listOf(1), vm.list.items.map { it.id })
        vm.setEnabled(vm.list.items[0], false); advanceUntilIdle()
        assertEquals(R.string.rule_disabled_successfully, toasts.last())
        vm.requestDelete(vm.list.items[0]); vm.confirmDelete(); advanceUntilIdle()
        assertTrue(repo.rules.none { it.id == 1 })
    }

    @Test fun categoryRules() = runTest {
        val repo = FakeRuleRepo()
        val vm = CategoryRulesViewModel(repo); vm.reload(); advanceUntilIdle()
        vm.move(0, 1); advanceUntilIdle()
        assertEquals(listOf(11L, 10L, 12L), vm.list.items.map { it.id })
        assertEquals(listOf(11L, 10L, 12L), repo.put)
        vm.enterSelection(); vm.toggleAll(); assertTrue(vm.allSelected)
        vm.toggle(12); vm.requestBatchDelete(); vm.batchDelete(); advanceUntilIdle()
        assertEquals(listOf(11L, 10L), repo.removed)
        assertFalse(vm.selecting)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RuleManageScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun searchWithoutMatchesShowsNoMatchHint() {
        val repo = FakeRuleRepo()
        val d = DataRulesViewModel(repo, debounceMs = 0).apply { refresh() }
        val c = CategoryRulesViewModel(repo).apply { reload() }
        compose.setContent { TestTheme { RuleManageScreen(d, c, null, {}, {}) } }
        d.openSearch(); d.onSearch("98765")
        compose.waitForIdle()
        compose.onNodeWithText("No matching rules").assertExists()
        compose.onNodeWithText("Try another keyword, or create a rule from the Data page").assertExists()
    }

    @Test fun tabs() {
        val repo = FakeRuleRepo()
        val d = DataRulesViewModel(repo, debounceMs = 0).apply { refresh() }
        val c = CategoryRulesViewModel(repo).apply { reload() }
        val edits = mutableListOf<String>()
        compose.setContent { TestTheme { RuleManageScreen(d, c, null, { edits += "r${it.id}" }, { edits += "c${it?.id}" }) } }
        compose.onNodeWithTag(RuleTags.edit(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(RuleTags.enable(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertFalse(repo.rules[0].enabled)
        compose.onNodeWithTag(RuleTags.delete(1)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, d.pendingDelete?.id)
        d.cancelDelete()
        // 设计稿胶囊筛选：创建者可切换 / 取消
        compose.onNodeWithTag(RuleTags.chip("creatoruser")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("user", d.creator)
        compose.onNodeWithTag(RuleTags.chip("creatoruser")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("", d.creator)
        compose.onNodeWithTag(RuleTags.TAB_CATEGORY).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(RuleTags.catEdit(11)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(RuleTags.ADD).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(RuleTags.catDown(10)).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals(listOf(11L, 10L, 12L), c.list.items.map { it.id })
        compose.onNodeWithTag(RuleTags.BATCH).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(RuleTags.SELECT_ALL).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(3, c.selected.size)
        assertEquals(listOf("r1", "c11", "cnull"), edits)
    }
}
