package net.ankio.auto.ui.screen.analysis

import com.google.gson.JsonArray
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** 原生 AI 分析报告的数据模型（统计来自账单汇总，叙述来自 AI JSON） */
data class AnalysisReport(
    val period: String,
    val income: Double,
    val expense: Double,
    val healthScore: Int?,
    val identity: String,
    val headline: String,
    val tags: List<ReportTag>,
    val categories: List<ReportSlice>,
    val daily: List<ReportDay>,
    val merchants: List<ReportMerchant>,
    val insights: List<ReportInsight>,
) {
    val balance get() = income - expense
}

data class ReportTag(val text: String, val kind: InsightKind)
data class ReportSlice(val name: String, val amount: Double, val percent: Double)
data class ReportDay(val label: String, val amount: Double)
data class ReportMerchant(val name: String, val amount: Double, val count: Int)
data class ReportInsight(val kind: InsightKind, val title: String, val text: String)

enum class InsightKind { HIGHLIGHT, RISK, ADVICE, SUMMARY }

private fun JsonObject.str(k: String) = get(k)?.takeIf { it.isJsonPrimitive }?.asString.orEmpty()
private fun JsonObject.num(k: String) = get(k)?.takeIf { it.isJsonPrimitive }?.let { runCatching { it.asDouble }.getOrNull() }
private fun JsonObject.obj(k: String) = get(k)?.takeIf { it.isJsonObject }?.asJsonObject
private fun JsonObject.arr(k: String): JsonArray = get(k)?.takeIf { it.isJsonArray }?.asJsonArray ?: JsonArray()
private fun JsonArray.objs() = mapNotNull { it.takeIf(JsonElement::isJsonObject)?.asJsonObject }

/** 去掉 HTML 标签与实体，<br> 转换行 */
fun plainText(html: String): String = html
    .replace(Regex("(?i)<br\\s*/?>"), "\n")
    .replace(Regex("<[^>]+>"), "")
    .replace("&nbsp;", " ").replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").replace("&quot;", "\"")
    .replace(Regex("[ \\t]+"), " ")
    .trim()

/** 标题去掉开头的 emoji/符号、替换字符(�)与括号冒号 */
fun cleanTitle(t: String): String {
    val s = t.replace("\uFFFD", "")
    var i = 0
    while (i < s.length) {
        val cp = s.codePointAt(i)
        if (Character.isLetterOrDigit(cp)) break
        i += Character.charCount(cp)
    }
    return s.substring(i).trim().trimEnd('】', '：', ':', ' ')
}

/**
 * 拆出 AI 文案开头的小标题：<b>标题：</b>正文 / <strong>【标题】</strong>正文；
 * 没有小标题时使用 [fallback]。
 */
fun splitTitle(html: String, fallback: String): Pair<String, String> {
    val m = Regex("^\\s*<(b|strong)>(.*?)</\\1>(.*)$", RegexOption.DOT_MATCHES_ALL).find(html)
    if (m != null) {
        val t = cleanTitle(plainText(m.groupValues[2]))
        val body = plainText(m.groupValues[3]).trimStart('：', ':', ' ', '\n')
        if (t.isNotBlank() && body.isNotBlank()) return t to body
    }
    return fallback to plainText(html)
}

private fun kindOf(cls: String) = when {
    cls.contains("danger") || cls.contains("warning") -> InsightKind.RISK
    cls.contains("success") -> InsightKind.HIGHLIGHT
    else -> InsightKind.SUMMARY
}

/**
 * 把账单区间补齐成逐日序列（最多 62 天，超出时沿用汇总给出的日期点）。
 */
fun fillDaily(labels: List<String>, amounts: List<Double>, start: Long, end: Long): List<ReportDay> {
    val byDay = labels.zip(amounts).toMap()
    val days = ((end - start) / 86_400_000L + 1).toInt()
    if (start <= 0 || end <= start || days > 62) return labels.zip(amounts).map { (l, a) -> ReportDay(l, a) }
    val f = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val c = Calendar.getInstance().apply { timeInMillis = start }
    return List(days) {
        val key = f.format(c.time); c.add(Calendar.DAY_OF_MONTH, 1)
        ReportDay(key, byDay[key] ?: 0.0)
    }
}

/** 由 AI 结果与账单汇总构建报告；汇总缺失时退回 AI 字段 */
fun buildAnalysisReport(ai: JsonObject, summary: JsonObject?, period: String, start: Long, end: Long): AnalysisReport {
    val basic = summary?.obj("basicStats")
    val income = basic?.num("totalIncome") ?: ai.num("totalIncome") ?: 0.0
    val expense = basic?.num("totalExpense") ?: ai.num("totalExpense") ?: 0.0

    val slices = summary?.arr("expenseByCategory")?.objs()?.map {
        ReportSlice(it.str("category"), it.num("amount") ?: 0.0, it.num("percentage") ?: 0.0)
    }.orEmpty().ifEmpty {
        val tree = ai.arr("treeData").objs().map { it.str("name") to (it.num("value") ?: 0.0) }
        val total = tree.sumOf { it.second }.takeIf { it > 0 } ?: 1.0
        tree.map { (n, v) -> ReportSlice(n, v, v * 100 / total) }
    }.filter { it.amount > 0 }.sortedByDescending { it.amount }

    val trend = summary?.obj("trend")
    val daily = if (trend != null) fillDaily(
        trend.arr("labels").map { it.asString }, trend.arr("expenses").map { it.asDouble }, start, end
    ) else emptyList()

    val merchants = summary?.obj("merchantAnalysis")?.arr("topByAmount")?.objs()?.map {
        ReportMerchant(it.str("merchant"), it.num("amount") ?: 0.0, it.num("count")?.toInt() ?: 0)
    }.orEmpty().filter { it.name.isNotBlank() }.take(5)

    val tags = ai.arr("tags").objs().map { ReportTag(it.str("text"), kindOf(it.str("type") + it.str("class"))) }
        .filter { it.text.isNotBlank() }

    val insights = buildList {
        fun add(kind: InsightKind, key: String, fallback: String) {
            val v = ai.str(key); if (v.isBlank()) return
            val (t, b) = splitTitle(v, fallback); if (b.isNotBlank()) add(ReportInsight(kind, t, b))
        }
        add(InsightKind.HIGHLIGHT, "consumeAnalysis1", "消费洞察")
        add(InsightKind.HIGHLIGHT, "consumeAnalysis2", "结构变化")
        add(InsightKind.HIGHLIGHT, "preferenceAnalysis", ai.str("preferenceSubtitle").ifBlank { "消费偏好" })
        add(InsightKind.HIGHLIGHT, "timePatternAnalysis", ai.str("timePatternSubtitle").ifBlank { "时间规律" })
        add(InsightKind.RISK, "outlierAnalysis", "独秀指数")
        add(InsightKind.RISK, "largeTransactionAnalysis", "大额交易")
        add(InsightKind.RISK, "latteFactorAnalysis", "拿铁因子")
        add(InsightKind.RISK, "warningBox", "风险提示")
        ai.arr("actions").forEach { e ->
            val v = runCatching { e.asString }.getOrNull() ?: return@forEach
            val (t, b) = splitTitle(v, "建议"); if (b.isNotBlank()) add(ReportInsight(InsightKind.ADVICE, t, b))
        }
        add(InsightKind.SUMMARY, "conclusion1", "综合结论")
        add(InsightKind.SUMMARY, "conclusion2", "综合结论")
        add(InsightKind.SUMMARY, "expertSummary", "专家总结")
    }

    return AnalysisReport(
        period = period,
        income = income,
        expense = expense,
        healthScore = ai.num("healthScore")?.toInt(),
        identity = plainText(ai.str("identity")),
        headline = plainText(ai.str("headerDescription")),
        tags = tags,
        categories = slices,
        daily = daily,
        merchants = merchants,
        insights = insights,
    )
}
