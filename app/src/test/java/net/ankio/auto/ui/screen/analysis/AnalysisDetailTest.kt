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
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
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
        assertTrue(json.content is AnalysisContent.Native)
        val js = mutableListOf<String>()
        legacy.togglePrivacy()
        legacy.onWebReady { js += it }
        legacy.togglePrivacy()
        assertEquals(listOf("togglePrivacyMode(true)", "togglePrivacyMode(false)"), js)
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

private const val AI = """{"totalIncome":0,"totalExpense":229,"healthScore":62,"identity":"<b>理性派</b>","headerDescription":"基于<strong>这个月</strong>支出",
"tags":[{"text":"无收入","type":"warning"},{"text":"理性消费","type":"success"}],
"consumeAnalysis1":"<strong>【核心支出洞察】</strong><br>餐饮占 80%","outlierAnalysis":"<b>独秀指数分析：</b>本周期正常",
"actions":["<b>预算设定：</b>为餐饮设上限","直接建议"],"conclusion1":"整体健康","treeData":[{"name":"餐饮","value":183.2},{"name":"交通","value":45.8}]}"""
private const val SUMMARY = """{"basicStats":{"totalIncome":100,"totalExpense":229},
"expenseByCategory":[{"category":"交通","amount":45.8,"percentage":20},{"category":"餐饮","amount":183.2,"percentage":80}],
"trend":{"labels":["2026-10-03","2026-10-05"],"expenses":[10,219]},
"merchantAnalysis":{"topByAmount":[{"merchant":"Starbucks","amount":183.2,"count":4},{"merchant":"","amount":1,"count":1}]}}"""

class AnalysisReportBuilderTest {
    private fun obj(s: String) = com.google.gson.JsonParser.parseString(s).asJsonObject
    private val start = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).parse("2026-10-01")!!.time
    private val end = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.US).parse("2026-10-07 23:00")!!.time

    @Test fun buildsFromSummaryAndAi() {
        val r = buildAnalysisReport(obj(AI), obj(SUMMARY), "这个月", start, end)
        assertEquals(100.0, r.income, 0.0); assertEquals(229.0, r.expense, 0.0); assertEquals(-129.0, r.balance, 0.0)
        assertEquals(listOf("餐饮", "交通"), r.categories.map { it.name })
        assertEquals(7, r.daily.size); assertEquals(219.0, r.daily[4].amount, 0.0); assertEquals(0.0, r.daily[0].amount, 0.0)
        assertEquals(listOf("Starbucks"), r.merchants.map { it.name })
        assertEquals(62, r.healthScore); assertEquals("理性派", r.identity); assertEquals("基于这个月支出", r.headline)
        assertEquals(listOf(InsightKind.RISK, InsightKind.HIGHLIGHT), r.tags.map { it.kind })
        val i = r.insights
        assertEquals(ReportInsight(InsightKind.HIGHLIGHT, "核心支出洞察", "餐饮占 80%"), i[0])
        assertEquals(ReportInsight(InsightKind.RISK, "独秀指数分析", "本周期正常"), i[1])
        assertEquals(ReportInsight(InsightKind.ADVICE, "预算设定", "为餐饮设上限"), i[2])
        assertEquals(ReportInsight(InsightKind.ADVICE, "建议", "直接建议"), i[3])
        assertEquals(InsightKind.SUMMARY, i[4].kind)
    }

    @Test fun fallsBackToAiTreeWithoutSummary() {
        val r = buildAnalysisReport(obj(AI), null, "这个月", start, end)
        assertEquals(229.0, r.expense, 0.0)
        assertEquals(80.0, r.categories[0].percent, 0.01)
        assertTrue(r.daily.isEmpty() && r.merchants.isEmpty())
    }

    @Test fun plainTextAndMoney() {
        assertEquals("a\nb & c", plainText("<b>a</b><br/>b &amp; c"))
        assertEquals("¥1,234.50", money(1234.5, false)); assertEquals("¥****", money(1234.5, true))
        assertEquals("-¥229.00", money(-229.0, false))
        assertEquals("饮时消费习惯", cleanTitle("🎯 \uFFFD饮时消费习惯："))
        assertEquals("核心支出洞察", cleanTitle("【核心支出洞察】"))
        assertEquals("💡建议", splitTitle("<b>💡建议：</b>x", "f").first.let { "💡$it" })
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AnalysisReportScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun nativeReportRendersSections() {
        val vm = AnalysisDetailViewModel(1, { task(AI) }, { _, _, _ -> com.google.gson.JsonParser.parseString(SUMMARY).asJsonObject }) { B }.also { it.load() }
        var img = 0
        compose.setContent { TestTheme { AnalysisDetailScreen(vm, {}, {}, showWeb = false, onShareImage = { img++ }) } }
        compose.waitForIdle()
        listOf(ReportTags.HERO, ReportTags.DONUT, ReportTags.TREND, ReportTags.MERCHANTS).forEach {
            compose.onNodeWithTag(it, useUnmergedTree = true).assertExists()
        }
        assertTrue(compose.onAllNodesWithTag(ReportTags.INSIGHT, useUnmergedTree = true).fetchSemanticsNodes().size >= 4)
        compose.onNodeWithText("¥229.00", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(AnalysisTags.PRIVACY).performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithText("¥****", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty().let(::assertTrue)
    }
}
