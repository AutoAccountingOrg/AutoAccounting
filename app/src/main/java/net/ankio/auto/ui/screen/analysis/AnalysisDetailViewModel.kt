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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import kotlinx.coroutines.launch
import net.ankio.auto.R
import org.ezbook.server.db.model.AnalysisTaskModel


/** 报告品牌信息：logo(base64 data url)、应用名、生成时间 */
data class ReportBranding(val logo: String, val appName: String, val time: String)

sealed interface AnalysisContent {
    data class Legacy(val html: String) : AnalysisContent
    /** JSON 结果：原生 Compose 报告 */
    data class Native(val report: AnalysisReport) : AnalysisContent
}

fun isJsonResult(data: String) = !data.trimStart().startsWith("<") && data.contains('{')

private val REPORT_LABELS = linkedMapOf(
    "reportTitle" to "财务全景透视报告",
    "healthScoreLabel" to "AI 财务健康分",
    "incomeLabel" to "总收入 (含工资/理财)",
    "expenseLabel" to "本月总支出",
    "outlierLabel" to "独秀指数 (Outlier)",
    "consumeTitle" to "🧩 消费结构分析",
    "radarTitle" to "🚀 结构画像雷达",
    "riskTitle" to "<span>⚠️</span> 异常风险",
    "behaviorTitle" to "🔍 消费画像与行为规律",
    "conclusionTitle" to "<span>⚖️</span> 综合结论与健康等级",
    "actionTitle" to "<span>✅</span> 行动清单",
    "executionTitle" to "✅ 执行优先级",
    "recordQualityTitle" to "🧭 记录质量提升",
)

/** 给 AI JSON 结果补上固定文案和品牌信息；解析失败返回 null */
fun buildReportJson(json: String, b: ReportBranding): String? = runCatching {
    val obj = JsonParser.parseString(org.ezbook.server.tools.extractJsonObject(json) ?: json) as JsonObject
    REPORT_LABELS.forEach { (k, v) -> obj.addProperty(k, v) }
    obj.addProperty("logoBase64", b.logo)
    obj.addProperty("pageHeaderTitle", "${b.appName} • 财务分析")
    obj.addProperty("pageFooter", "由 ${b.appName} 生成 • ${b.time}")
    obj.toString()
}.getOrNull()

/** 旧版 HTML 结果包装成完整页面（含隐私模式脚本） */
fun wrapLegacyHtml(content: String, b: ReportBranding): String = """
<!DOCTYPE html><html><head><meta charset="UTF-8"><meta name="viewport" content="width=device-width, initial-scale=1.0">
<style>
    :root { --text-primary: #1f2937; --text-secondary: #6b7280; }
    @media (prefers-color-scheme: dark) { :root { --text-primary: #e5e7eb; --text-secondary: #9ca3af; } }
    body { padding: 1.5rem; font-family: sans-serif; color: var(--text-primary); }
    .header { display: flex; align-items: center; gap: 12px; padding-bottom: 1.5rem; }
    .logo img { width: 28px; height: 28px; border-radius: 6px; }
    .period-title { font-size: 18px; font-weight: 600; margin: 0; }
    .footer { text-align: center; padding: 1.5rem; color: var(--text-secondary); font-size: 14px; }
</style>
<script>
    function togglePrivacyMode(enabled) {
        function processTextNodes(node) {
            if (node.nodeType === Node.TEXT_NODE) {
                if (enabled) {
                    if (/¥\s*-?[\d,.]+/.test(node.nodeValue)) {
                        if (!node._originalText) node._originalText = node.nodeValue;
                        node.nodeValue = node.nodeValue.replace(/¥\s*-?[\d,.]+/g, '¥***');
                    }
                } else if (node._originalText) {
                    node.nodeValue = node._originalText;
                    delete node._originalText;
                }
            } else if (node.nodeType === Node.ELEMENT_NODE) {
                node.childNodes.forEach(processTextNodes);
            }
        }
        processTextNodes(document.body);
    }
</script>
</head><body>
    <div class="header">
        <div class="logo">${if (b.logo.isNotEmpty()) "<img src=\"${b.logo}\">" else "💰"}</div>
        <p class="period-title">${b.appName} • 财务分析</p>
    </div>
    <div class="content">$content</div>
    <div class="footer">由 ${b.appName} 生成 • ${b.time}</div>
</body></html>
""".trimIndent()

fun interface AnalysisTaskRepository { suspend fun task(id: Long): AnalysisTaskModel? }

/** 账单汇总（bill/summary）：为原生报告提供图表数据 */
fun interface AnalysisSummaryRepository { suspend fun summary(start: Long, end: Long, period: String): JsonObject? }

class AnalysisDetailViewModel(
    private val taskId: Long,
    private val repo: AnalysisTaskRepository,
    private val summaryRepo: AnalysisSummaryRepository = AnalysisSummaryRepository { _, _, _ -> null },
    private val branding: () -> ReportBranding,
) : ViewModel() {
    var task by mutableStateOf<AnalysisTaskModel?>(null); private set
    var content by mutableStateOf<AnalysisContent?>(null); private set
    var loading by mutableStateOf(true); private set
    /** 致命错误（字符串资源），宿主提示后返回 */
    var error by mutableStateOf<Int?>(null); private set
    var privacy by mutableStateOf(false); private set
    /** WebView 就绪后由宿主注入 */
    var runJs: ((String) -> Unit)? = null
        private set

    fun load() {
        if (taskId < 0) { error = R.string.analysis_result_not_found; loading = false; return }
        viewModelScope.launch {
            val t = runCatching { repo.task(taskId) }.getOrNull()
            loading = false
            val data = t?.resultHtml
            if (t == null || data.isNullOrBlank()) { error = R.string.analysis_result_not_found; return@launch }
            task = t
            content = when {
                !isJsonResult(data) -> AnalysisContent.Legacy(wrapLegacyHtml(data, branding()))
                data.trim() == "{}" -> { error = R.string.analysis_result_empty; null }
                else -> nativeReport(t, data) ?: run { error = R.string.analysis_result_parse_error; null }
            }
        }
    }

    private suspend fun nativeReport(t: AnalysisTaskModel, data: String): AnalysisContent? {
        val json = org.ezbook.server.tools.extractJsonObject(data) ?: return null
        val ai = runCatching { JsonParser.parseString(json).asJsonObject }.getOrNull() ?: return null
        val summary = runCatching { summaryRepo.summary(t.startTime, t.endTime, t.title) }.getOrNull()
        return AnalysisContent.Native(buildAnalysisReport(ai, summary, t.title, t.startTime, t.endTime))
    }

    /** 分享图页脚 */
    val footer: String get() = branding().let { "由 ${it.appName} 生成 • ${it.time}" }

    /** 旧版 HTML 结果的 WebView 加载完成 */
    fun onWebReady(js: (String) -> Unit) {
        runJs = js
        if (privacy) js("togglePrivacyMode(true)")
    }

    fun togglePrivacy() {
        privacy = !privacy
        runJs?.invoke("togglePrivacyMode($privacy)")
    }

    val isJson get() = content is AnalysisContent.Native
}
