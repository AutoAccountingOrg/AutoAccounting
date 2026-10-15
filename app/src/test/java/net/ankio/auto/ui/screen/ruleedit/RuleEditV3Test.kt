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

package net.ankio.auto.ui.screen.ruleedit

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import com.google.gson.JsonObject
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.DataType
import org.ezbook.server.db.model.AppDataModel
import org.ezbook.server.db.model.RuleModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private const val FORM = """{"name":"N","systemRuleName":"rule_1","regex":"(\\d+)","type":"Expend","money":"$1","shopName":"","shopItem":"","accountNameFrom":"","accountNameTo":"","fee":"","currency":"CNY","time":"","testData":"pay 12"}"""

private class FakeRepo : RuleEditRepository {
    val saved = mutableListOf<RuleModel>()
    var runResult = "{\"money\":\"12\"}"
    var ai: JsonObject? = JsonObject().apply { addProperty("regex", "x") }
    var lastJs = ""
    override suspend fun save(rule: RuleModel) { saved += rule }
    override suspend fun run(js: String): String { lastJs = js; return runResult }
    override suspend fun aiRegex(testData: String, existingRegex: String) = ai
}

class RuleEditV3ViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun builder() {
        val r = RuleJsBuilder.newRule(AppDataModel().apply { app = "com.a"; type = DataType.NOTICE }, "T", 5)
        assertEquals("rule_5", r.systemRuleName)
        assertTrue(r.struct.contains("\"testData\":\"T\""))
        val f = RuleJsBuilder.parseForm(FORM)!!
        val js = RuleJsBuilder.ruleJs(f)
        assertTrue(js.contains("let rule_1 = {") && js.contains("new RegExp('(\\\\d+)')"))
        assertTrue(RuleJsBuilder.executableJs("rule_1", "a\"b", js).contains("window.data = \"a\\\"b\";"))
        assertEquals("{\n  \"a\": 1\n}", RuleJsBuilder.pretty("{\"a\":1}"))
        assertEquals("{bad", RuleJsBuilder.pretty("{bad"))
    }

    @Test fun actions() = runTest {
        val repo = FakeRepo(); val events = mutableListOf<RuleEditEvent>(); val js = mutableListOf<String>()
        val vm = RuleEditV3ViewModel(RuleModel().apply { struct = "{}" }, repo) { events += it }
        vm.onWebReady { js += it }
        assertEquals("webviewCallback.setData({})", js[0])
        vm.save("null")
        assertEquals(RuleEditEvent.Toast(R.string.error_text), events.removeAt(0))
        vm.test(FORM); advanceUntilIdle()
        assertTrue(repo.lastJs.contains("rule_1"))
        assertTrue((events.removeAt(0) as RuleEditEvent.Result).text.contains("\"money\": \"12\""))
        vm.ai(FORM); advanceUntilIdle()
        assertTrue(js[1].contains("\"testData\":\"pay 12\""))
        events.clear()
        vm.save(FORM); advanceUntilIdle()
        assertEquals("N", repo.saved.single().name)
        assertEquals(RuleEditEvent.Saved, events.last())
        repo.ai = JsonObject().apply { addProperty("error", "bad") }
        vm.ai(FORM); advanceUntilIdle()
        assertEquals(RuleEditEvent.Toast(R.string.rule_ai_generate_failed_with_reason, "bad"), events.last())
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RuleEditV3ScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun toolbar() {
        val vm = RuleEditV3ViewModel(RuleModel(), FakeRepo()) {}
        val acts = mutableListOf<RuleEditAction>()
        compose.setContent { TestTheme { RuleEditV3Screen(vm, {}, { acts += it }, showWeb = false) } }
        listOf(RuleEditTags.RUN, RuleEditTags.SAVE, RuleEditTags.AI).forEach {
            compose.onNodeWithTag(it).performSemanticsAction(SemanticsActions.OnClick)
        }
        assertEquals(listOf(RuleEditAction.RUN, RuleEditAction.SAVE, RuleEditAction.AI), acts)
    }
}
