package net.ankio.auto.ui.screen.analysis

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Summarize
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.ankio.auto.ui.screen.common.DesignCard
import net.ankio.auto.ui.screen.common.IconTile
import net.ankio.auto.ui.screen.common.SectionLabel
import net.ankio.auto.ui.screen.common.StatusTag
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeText
import java.util.Locale

object ReportTags {
    const val HERO = "report:hero"
    const val DONUT = "report:donut"
    const val TREND = "report:trend"
    const val MERCHANTS = "report:merchants"
    const val INSIGHT = "report:insight"
}

/** 图表色板（与设计令牌的强调/成功/警告/危险色搭配，固定以保证分享图一致） */
private val PALETTE = listOf(
    Color(0xFF3B82F6), Color(0xFF10B981), Color(0xFFF59E0B), Color(0xFFEF4444),
    Color(0xFF8B5CF6), Color(0xFF06B6D4), Color(0xFFEC4899), Color(0xFF94A3B8),
)

fun money(v: Double, privacy: Boolean): String =
    if (privacy) "¥****" else (if (v < 0) "-¥" else "¥") + String.format(Locale.US, "%,.2f", kotlin.math.abs(v))

/** 原生报告主体（放在可滚动容器内） */
@Composable
fun AnalysisReportContent(r: AnalysisReport, range: String, privacy: Boolean, footer: String, modifier: Modifier = Modifier) {
    val d = AnkioTheme.design
    Column(modifier.padding(horizontal = d.dimens.pageMargin), verticalArrangement = Arrangement.spacedBy(d.dimens.itemGap)) {
        Hero(r, range, privacy)
        if (r.categories.isNotEmpty()) {
            SectionLabel("支出构成")
            DesignCard(Modifier.testTag(ReportTags.DONUT)) { Donut(r.categories, r.expense, privacy) }
        }
        if (r.daily.count { it.amount > 0 } > 0) {
            SectionLabel("每日支出")
            DesignCard(Modifier.testTag(ReportTags.TREND)) { Trend(r.daily, privacy) }
        }
        if (r.merchants.isNotEmpty()) {
            SectionLabel("商户排行")
            DesignCard(Modifier.testTag(ReportTags.MERCHANTS)) { Merchants(r.merchants, privacy) }
        }
        if (r.insights.isNotEmpty()) {
            SectionLabel("AI 洞察")
            r.insights.forEach { InsightCard(it) }
        }
        ThemeText(footer, d.type.caption, d.colors.muted, Modifier.fillMaxWidth().padding(vertical = 12.dp))
        Spacer(Modifier.height(72.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Hero(r: AnalysisReport, range: String, privacy: Boolean) {
    val d = AnkioTheme.design
    val on = d.colors.onAccent
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(d.dimens.cardRadius))
            .background(Brush.linearGradient(listOf(d.colors.accent, d.colors.accent.copy(alpha = 0.78f))))
            .padding(d.dimens.cardPadding + 4.dp).testTag(ReportTags.HERO),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                ThemeText(r.period, d.type.cardTitle, on)
                ThemeText(range, d.type.rowSub, on.copy(alpha = 0.8f))
            }
            r.healthScore?.let { ScoreRing(it, on) }
        }
        Spacer(Modifier.height(16.dp))
        ThemeText("总支出", d.type.rowSub, on.copy(alpha = 0.8f))
        ThemeText(money(r.expense, privacy), d.type.bigNumber.copy(fontSize = 36.sp), on)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            HeroStat("收入", money(r.income, privacy), on, Modifier.weight(1f))
            HeroStat("结余", money(r.balance, privacy), on, Modifier.weight(1f))
            HeroStat("身份", r.identity.ifBlank { "—" }, on, Modifier.weight(1f))
        }
        if (r.headline.isNotBlank()) {
            Spacer(Modifier.height(12.dp))
            ThemeText(r.headline, d.type.body, on.copy(alpha = 0.92f))
        }
        if (r.tags.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                r.tags.forEach { StatusTag(it.text, on, on.copy(alpha = 0.18f)) }
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String, on: Color, modifier: Modifier) {
    val d = AnkioTheme.design
    Column(modifier) {
        ThemeText(label, d.type.caption, on.copy(alpha = 0.75f))
        ThemeText(value, d.type.rowTitle.copy(fontWeight = FontWeight.SemiBold), on, maxLines = 1)
    }
}

@Composable
private fun ScoreRing(score: Int, on: Color) {
    val d = AnkioTheme.design
    Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(58.dp)) {
            val w = 6.dp.toPx()
            drawArc(on.copy(alpha = 0.25f), -90f, 360f, false, style = Stroke(w))
            drawArc(on, -90f, 360f * score.coerceIn(0, 100) / 100f, false, style = Stroke(w, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            ThemeText("$score", d.type.cardTitle, on)
            ThemeText("健康分", d.type.caption.copy(fontSize = 9.sp), on.copy(alpha = 0.8f))
        }
    }
}

@Composable
private fun Donut(slices: List<ReportSlice>, total: Double, privacy: Boolean) {
    val d = AnkioTheme.design
    Row(Modifier.padding(d.dimens.cardPadding), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(132.dp), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(132.dp)) {
                val w = 22.dp.toPx()
                val sum = slices.sumOf { it.amount }.takeIf { it > 0 } ?: 1.0
                var start = -90f
                slices.forEachIndexed { i, s ->
                    val sweep = (s.amount / sum * 360).toFloat()
                    drawArc(PALETTE[i % PALETTE.size], start, (sweep - 1.5f).coerceAtLeast(0.5f), false,
                        topLeft = Offset(w / 2, w / 2), size = Size(size.width - w, size.height - w), style = Stroke(w))
                    start += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                ThemeText("支出", d.type.caption, d.colors.muted)
                ThemeText(money(total, privacy).substringBefore('.'), d.type.rowTitle.copy(fontWeight = FontWeight.Bold), d.colors.text)
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            slices.take(6).forEachIndexed { i, s ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(PALETTE[i % PALETTE.size]))
                    Spacer(Modifier.width(8.dp))
                    ThemeText(s.name, d.type.body, d.colors.text, Modifier.weight(1f), maxLines = 1)
                    ThemeText(String.format(Locale.US, "%.0f%%", s.percent), d.type.rowSub, d.colors.muted)
                }
            }
        }
    }
}

@Composable
private fun Trend(days: List<ReportDay>, privacy: Boolean) {
    val d = AnkioTheme.design
    val max = days.maxOf { it.amount }.takeIf { it > 0 } ?: 1.0
    val peak = days.maxBy { it.amount }
    val accent = d.colors.accent
    val track = d.colors.line
    Column(Modifier.padding(d.dimens.cardPadding)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ThemeText("峰值 ${peak.label.takeLast(5)}", d.type.rowSub, d.colors.muted, Modifier.weight(1f))
            ThemeText(money(peak.amount, privacy), d.type.rowTitle, d.colors.text)
        }
        Spacer(Modifier.height(10.dp))
        Canvas(Modifier.fillMaxWidth().height(96.dp)) {
            val n = days.size
            val gap = 3.dp.toPx()
            val bw = ((size.width - gap * (n - 1)) / n).coerceAtLeast(2f)
            days.forEachIndexed { i, day ->
                val x = i * (bw + gap)
                drawRoundRect(track, Offset(x, 0f), Size(bw, size.height), CornerRadius(bw / 2))
                val h = (day.amount / max * size.height).toFloat()
                if (h > 0) drawRoundRect(if (day === peak) accent else accent.copy(alpha = 0.55f),
                    Offset(x, size.height - h), Size(bw, h), CornerRadius(bw / 2))
            }
        }
        Spacer(Modifier.height(6.dp))
        Row {
            ThemeText(days.first().label.takeLast(5), d.type.caption, d.colors.muted, Modifier.weight(1f))
            ThemeText(days.last().label.takeLast(5), d.type.caption, d.colors.muted)
        }
    }
}

@Composable
private fun Merchants(list: List<ReportMerchant>, privacy: Boolean) {
    val d = AnkioTheme.design
    val max = list.maxOf { it.amount }.takeIf { it > 0 } ?: 1.0
    Column(Modifier.padding(d.dimens.cardPadding), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        list.forEachIndexed { i, m ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).clip(CircleShape).background(if (i == 0) d.colors.accent else d.colors.accentSoft),
                    contentAlignment = Alignment.Center) {
                    ThemeText("${i + 1}", d.type.caption.copy(fontWeight = FontWeight.Bold), if (i == 0) d.colors.onAccent else d.colors.accent)
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeText(m.name, d.type.rowTitle, d.colors.text, Modifier.weight(1f), maxLines = 1)
                        ThemeText(money(m.amount, privacy), d.type.rowTitle, d.colors.text)
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).height(4.dp).clip(RoundedCornerShape(2.dp)).background(d.colors.line)) {
                            Box(Modifier.fillMaxWidth((m.amount / max).toFloat().coerceIn(0.02f, 1f)).height(4.dp)
                                .clip(RoundedCornerShape(2.dp)).background(PALETTE[i % PALETTE.size]))
                        }
                        Spacer(Modifier.width(8.dp))
                        ThemeText("${m.count} 笔", d.type.caption, d.colors.muted)
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightCard(i: ReportInsight) {
    val d = AnkioTheme.design
    val (fg, bg, icon, label) = when (i.kind) {
        InsightKind.HIGHLIGHT -> Quad(d.colors.success, d.colors.successSoft, Icons.Filled.AutoAwesome, "亮点")
        InsightKind.RISK -> Quad(d.colors.danger, d.colors.dangerSoft, Icons.Filled.WarningAmber, "风险")
        InsightKind.ADVICE -> Quad(d.colors.warning, d.colors.warningSoft, Icons.Filled.Lightbulb, "建议")
        InsightKind.SUMMARY -> Quad(d.colors.accent, d.colors.accentSoft, Icons.Filled.Summarize, "结论")
    }
    DesignCard(Modifier.testTag(ReportTags.INSIGHT)) {
        Row(Modifier.padding(d.dimens.cardPadding)) {
            IconTile(icon, size = 36.dp, radius = 11.dp, tint = fg, background = bg)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(i.title, d.type.rowTitle.copy(fontWeight = FontWeight.SemiBold), d.colors.text, Modifier.weight(1f))
                    StatusTag(label, fg, bg)
                }
                Spacer(Modifier.height(4.dp))
                ThemeText(i.text, d.type.body, d.colors.text.copy(alpha = 0.82f))
            }
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
