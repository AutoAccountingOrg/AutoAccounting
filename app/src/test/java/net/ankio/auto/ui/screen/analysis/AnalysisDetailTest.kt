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

package net.ankio.auto.ui.screen.analysis

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.db.model.AnalysisTaskModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val B = ReportBranding("LOGO", "AA", "2026-10-15 10:00")
private fun task(result: String?) = AnalysisTaskModel().apply { id = 1; title = "T"; resultHtml = result }

class AnalysisDetailViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun pure() {
        assertTrue(isJsonResult("  {\"a\":1}"))
        val j = buildReportJson("{\"a\":1}", B)!!
        assertTrue(j.contains("\"a\":1") && j.contains("\"logoBase64\":\"LOGO\"") && j.contains("由 AA 生成"))
        assertNull(buildReportJson("{bad", B))
        // 宽松解析：代码块围栏、think 标签、前后说明文字
        assertTrue(isJsonResult("```json\n{\"a\":1}\n```"))
        assertTrue(buildReportJson("<think>x</think>```json\n{\"a\":1}\n``` done", B)!!.contains("\"a\":1"))
        assertTrue(wrapLegacyHtml("<b>x</b>", B).contains("<div class=\"content\"><b>x</b></div>"))
    }

    @Test fun states() = runTest {
        fun vm(r: String?) = AnalysisDetailViewModel(1, { task(r) }) { B }.also { it.load() }
        val json = vm("{\"a\":1}"); val legacy = vm("<p>x</p>"); val empty = vm("{}"); val bad = vm("{oops"); val none = vm(null)
        advanceUntilIdle()
        assertTrue(json.isJson)
        assertTrue(legacy.content is AnalysisContent.Legacy)
        assertEquals(R.string.analysis_result_empty, empty.error)
        assertEquals(R.string.analysis_result_parse_error, bad.error)
        assertEquals(R.string.analysis_result_not_found, none.error)
        val js = mutableListOf<String>()
        json.togglePrivacy()
        json.onWebReady { js += it }
        json.togglePrivacy()
        assertTrue(js[0].startsWith("setJson("))
        assertEquals(listOf("togglePrivacyMode(true)", "togglePrivacyMode(false)"), js.drop(1))
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AnalysisDetailScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun shareAndPrivacy() {
        val vm = AnalysisDetailViewModel(1, { task("<p>x</p>") }) { B }.also { it.load() }
        var shared = 0
        compose.setContent { TestTheme { AnalysisDetailScreen(vm, {}, { shared++ }, showWeb = false) } }
        compose.onNodeWithTag(AnalysisTags.SUBTITLE).assertIsDisplayed()
        compose.onNodeWithTag(AnalysisTags.SHARE).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(AnalysisTags.PRIVACY).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, shared)
        assertTrue(vm.privacy)
    }
}
