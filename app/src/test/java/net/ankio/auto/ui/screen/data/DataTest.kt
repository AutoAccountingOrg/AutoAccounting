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

package net.ankio.auto.ui.screen.data

import android.app.Application
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.DataType
import org.ezbook.server.db.model.AppDataModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

internal fun data(id: Long, app: String = "com.a", type: DataType = DataType.NOTICE, rule: String = "") =
    AppDataModel().apply { this.id = id; this.app = app; this.type = type; this.rule = rule; match = rule.isNotEmpty(); this.data = "d$id" }

internal class FakeDataRepo(vararg init: AppDataModel) : DataRepository {
    val items = init.toMutableList()
    val queries = mutableListOf<String>()
    override suspend fun list(app: String, type: String, match: Boolean?, page: Int, limit: Int, search: String): List<AppDataModel> {
        queries += "$app|$type|$match|$search"
        if (page > 1) return emptyList()
        return items.filter { (app.isEmpty() || it.app == app) && (type.isEmpty() || it.type.name == type) && (match == null || it.match == match) && it.data.contains(search) }
    }
    override suspend fun apps() = items.associate { it.app to it.app.uppercase() }
    override suspend fun delete(id: Long) { items.removeAll { it.id == id } }
    override suspend fun clear() { items.clear() }
}

class DataViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun ruleName() {
        assertEquals("支付宝", extractRuleName("[支付宝]收款"))
        assertEquals("plain", extractRuleName("plain"))
    }

    @Test fun issues() {
        val item = data(1, rule = "[x]y").apply { version = "3" }
        val (t, b) = ruleBugIssue(item, "1.0", "U", "T", "desc")
        assertEquals("[Bug Report][NOTICE]com.a", t)
        assertTrue(b.contains("[x]y (规则版本: 3)") && b.contains("[数据过期时间：T](U)") && b.endsWith("desc"))
        val (t2, b2) = ruleHelpIssue(item, "1.0", "", "U", "T")
        assertEquals("[Adaptation Request][NOTICE]com.a", t2)
        assertTrue(b2.contains("未知"))
    }

    @Test fun filtersDeleteClear() = runTest {
        val repo = FakeDataRepo(data(1), data(2, "com.b", DataType.OCR, "[r]x"))
        val vm = DataViewModel(repo, 0)
        advanceUntilIdle()
        assertEquals(2, vm.list.items.size)
        vm.filterType(DataType.OCR); advanceUntilIdle()
        assertEquals(listOf(2L), vm.list.items.map { it.id })
        vm.filterType(null); vm.filterMatch(false); advanceUntilIdle()
        assertEquals(listOf(1L), vm.list.items.map { it.id })
        vm.filterMatch(null); vm.filterApp("com.b"); advanceUntilIdle()
        assertEquals(listOf(2L), vm.list.items.map { it.id })
        vm.filterApp(""); vm.onSearch("d1"); advanceUntilIdle()
        assertEquals(listOf(1L), vm.list.items.map { it.id })
        vm.closeSearch(); advanceUntilIdle()
        vm.requestDelete(vm.list.items[0]); vm.confirmDelete(); advanceUntilIdle()
        assertEquals(listOf(2L), repo.items.map { it.id })
        vm.loadApps(); advanceUntilIdle()
        assertEquals(mapOf("com.b" to "COM.B"), vm.apps)
        vm.requestClear(); vm.clearAll(); advanceUntilIdle()
        assertTrue(vm.list.items.isEmpty())
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DataScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun emptyShowsDesignHint() {
        val vm = DataViewModel(FakeDataRepo(), 0)
        compose.setContent { TestTheme { DataScreen(vm, object : DataActions {
            override fun test(item: AppDataModel) {}
            override fun content(item: AppDataModel) {}
            override fun image(item: AppDataModel) {}
            override fun createRule(item: AppDataModel) {}
            override fun upload(item: AppDataModel) {}
        }) } }
        compose.waitForIdle()
        compose.onNodeWithText("Raw content captured after a payment shows up here").assertExists()
    }

    @Test fun actions() {
        val repo = FakeDataRepo(data(1), data(2, rule = "[r]x"))
        val vm = DataViewModel(repo, 0)
        val calls = mutableListOf<String>()
        val actions = object : DataActions {
            override fun test(item: AppDataModel) { calls += "test${item.id}" }
            override fun content(item: AppDataModel) { calls += "content${item.id}" }
            override fun image(item: AppDataModel) { calls += "image${item.id}" }
            override fun createRule(item: AppDataModel) { calls += "create${item.id}" }
            override fun upload(item: AppDataModel) { calls += "upload${item.id}" }
        }
        compose.setContent { TestTheme { DataScreen(vm, actions) } }
        // 设计稿：「原文」常驻；未识别项主操作为「创建规则」
        compose.onNodeWithTag(DataTags.raw(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(DataTags.test(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(DataTags.create(2)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(DataTags.upload(2)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("content1", "test1", "create2", "upload2"), calls)
        compose.onNodeWithTag(DataTags.row(1)).performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()
        assertEquals(1L, vm.pendingDelete?.id)
        vm.cancelDelete()
        compose.onNodeWithTag(DataTags.CLEAR).performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(vm.confirmClear)
        compose.onNodeWithTag(DataTags.SEARCH).performSemanticsAction(SemanticsActions.OnClick)
        assertTrue(vm.searching)
    }

    @Test fun chipsFilterByMatchAndType() {
        val vm = DataViewModel(FakeDataRepo(data(1), data(2, rule = "[r]x")), 0)
        val none = object : DataActions {
            override fun test(item: AppDataModel) {}
            override fun content(item: AppDataModel) {}
            override fun image(item: AppDataModel) {}
            override fun createRule(item: AppDataModel) {}
            override fun upload(item: AppDataModel) {}
        }
        compose.setContent { TestTheme { DataScreen(vm, none) } }
        compose.onNodeWithTag(DataTags.chip("unmatched")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(false, vm.match)
        compose.onNodeWithTag(DataTags.chip("OCR")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(DataType.OCR, vm.type)
        compose.onNodeWithTag(DataTags.chip("all")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(null, vm.match); assertEquals(null, vm.type)
    }
}

class DataPreviewTest {
    @Test fun smsJsonShowsSenderAndBody() {
        val p = dataPreview("""{"sender":"95588","body":"您尾号1234的储蓄卡\n支出25.00元","t":1}""")
        assertEquals("95588", p.title)
        assertEquals("您尾号1234的储蓄卡 支出25.00元", p.body)
    }

    @Test fun notificationJsonUsesTitleAndText() {
        assertEquals(DataPreview("微信支付", "支付成功 ¥12.00"), dataPreview("""{"title":"微信支付","text":"支付成功 ¥12.00","t":1}"""))
    }

    @Test fun plainOrUnknownJsonFallsBackToSquashedRaw() {
        assertEquals(DataPreview("", "a b c"), dataPreview("a\n  b   c"))
        val p = dataPreview("""{"amount":1}""")
        assertEquals("", p.title); assertEquals("""{"amount":1}""", p.body)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DataCardScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    /** 状态胶囊区分已识别/未识别；预览默认最多两行，点击展开 */
    @Test fun statusChipAndExpandablePreview() {
        val long = (1..60).joinToString(" ") { "card$it" } // Robolectric 无 CJK 字形，用 ASCII 长文本
        val repo = FakeDataRepo(data(1).apply { data = """{"sender":"95588","body":"$long"}""" }, data(2, rule = "[r]x"))
        val vm = DataViewModel(repo, 0)
        val actions = object : DataActions {
            override fun test(item: AppDataModel) {}
            override fun content(item: AppDataModel) {}
            override fun image(item: AppDataModel) {}
            override fun createRule(item: AppDataModel) {}
            override fun upload(item: AppDataModel) {}
        }
        compose.setContent { TestTheme { DataScreen(vm, actions) } }
        compose.onNodeWithTag(DataTags.status(1), useUnmergedTree = true).assertTextEquals("Unmatched")
        compose.onNodeWithTag(DataTags.status(2), useUnmergedTree = true).assertTextEquals("Matched")
        // 折叠时长文本最多两行（body2 两行约 35dp）
        val collapsed = compose.onNodeWithTag(DataTags.preview(1), useUnmergedTree = true).getUnclippedBoundsInRoot().height
        assertTrue("collapsed=$collapsed", collapsed.value <= 40f)
        compose.onNodeWithTag(DataTags.content(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(DataTags.raw(1)).assertExists()
    }
}
