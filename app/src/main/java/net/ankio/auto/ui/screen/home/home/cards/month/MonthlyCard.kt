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

package net.ankio.auto.ui.screen.home.home.cards.month

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.DesignCard
import net.ankio.auto.utils.BillTool
import net.ankio.theme.AnkioTheme
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeText

object MonthlyCardTags {
    const val CARD = "month:card"
    const val AI = "month:ai"
    const val STATS = "month:stats"
    const val SYNC = "month:sync"
}

@Composable
fun MonthlyCardContent(
    vm: MonthlyCardViewModel = viewModel(),
    onNavigateToAiSummary: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onSyncBills: () -> Unit = { BillTool.syncBills() },
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        vm.refresh()
    }

    MonthlyCardContent(
        incomeAmount = vm.incomeAmount,
        expenseAmount = vm.expenseAmount,
        balanceAmount = vm.balanceAmount,
        showAiButton = vm.showAiButton,
        showSyncButton = vm.showSyncButton,
        onTogglePrivacy = { vm.togglePrivacy() },
        onNavigateToAiSummary = onNavigateToAiSummary,
        onNavigateToStatistics = onNavigateToStatistics,
        onSyncBills = onSyncBills,
    )
}

/**
 * 本月概览（设计稿）：「本月支出」标签 + 大号金额，下方收入 / 结余，
 * 底部为 AI 分析 / 统计 / 同步 轻量胶囊按钮。点击金额区切换隐私模式。
 */
@Composable
internal fun MonthlyCardContent(
    incomeAmount: String,
    expenseAmount: String,
    balanceAmount: String,
    showAiButton: Boolean,
    showSyncButton: Boolean,
    onTogglePrivacy: () -> Unit,
    onNavigateToAiSummary: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onSyncBills: () -> Unit,
) {
    val d = AnkioTheme.design
    DesignCard {
        Column(
            Modifier.fillMaxWidth().testTag(MonthlyCardTags.CARD).clickable(onClick = onTogglePrivacy)
                .padding(start = d.dimens.cardPadding, end = d.dimens.cardPadding, top = d.dimens.cardPadding, bottom = 12.dp),
        ) {
            ThemeText(stringResource(R.string.home_month_expense), d.type.rowSub, d.colors.muted)
            Spacer(Modifier.height(4.dp))
            ThemeText("¥$expenseAmount", d.type.bigNumber, d.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                MiniStat(stringResource(R.string.home_month_income), incomeAmount)
                MiniStat(stringResource(R.string.home_month_balance), balanceAmount)
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (showAiButton) PillButton(Icons.Filled.AutoAwesome, stringResource(R.string.btn_ai_analysis), MonthlyCardTags.AI, onNavigateToAiSummary)
            PillButton(Icons.Filled.Analytics, stringResource(R.string.btn_bill_statistics), MonthlyCardTags.STATS, onNavigateToStatistics)
            if (showSyncButton) PillButton(Icons.Filled.Sync, stringResource(R.string.btn_bill_sync), MonthlyCardTags.SYNC, onSyncBills)
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String) {
    val d = AnkioTheme.design
    Row(verticalAlignment = Alignment.CenterVertically) {
        ThemeText(label, d.type.rowSub, d.colors.muted)
        Spacer(Modifier.width(4.dp))
        ThemeText("¥$value", d.type.rowSub.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), d.colors.text, maxLines = 1)
    }
}

/** 底色胶囊按钮（页面底色 + 强调色图标） */
@Composable
private fun PillButton(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) {
    val d = AnkioTheme.design
    Row(
        Modifier.clip(RoundedCornerShape(99.dp)).background(d.colors.bg).testTag(tag).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ThemeIcon(icon, null, Modifier.size(16.dp), tint = d.colors.accent)
        Spacer(Modifier.width(4.dp))
        ThemeText(label, d.type.rowSub, d.colors.text, maxLines = 1)
    }
}

@PreviewAll
@Composable
private fun MonthlyCardPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) {
        MonthlyCardContent(
            incomeAmount = "8,338.00",
            expenseAmount = "3,421.60",
            balanceAmount = "4,916.40",
            showAiButton = true,
            showSyncButton = true,
            onTogglePrivacy = {},
            onNavigateToAiSummary = {},
            onNavigateToStatistics = {},
            onSyncBills = {},
        )
    }
}
