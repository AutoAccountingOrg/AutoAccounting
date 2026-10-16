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

package net.ankio.auto.ui.screen.aisummary

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import net.ankio.auto.ui.screen.common.StatusTag
import net.ankio.auto.ui.screen.common.DesignCard
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.PagedLazyColumn
import net.ankio.auto.ui.screen.common.PeriodMenuButton
import net.ankio.auto.utils.DateUtils
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.AnalysisTaskStatus
import org.ezbook.server.db.model.AnalysisTaskModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object AiSummaryTags {
    const val CREATE = "ai_summary_create"
    const val CLEAR = "ai_summary_clear"
    fun row(id: Long) = "ai_summary_row_$id"
    fun status(id: Long) = "ai_summary_status_$id"
}

@Composable
fun AiSummaryScreen(viewModel: AiSummaryViewModel, onBack: () -> Unit, onOpen: (Long) -> Unit) {
    val colors = AnkioTheme.colorScheme
    Box(Modifier.fillMaxSize()) {
        ListPage(stringResource(R.string.ai_summary_title), onBack, actions = {
            ThemeIconButton(onClick = viewModel::requestClear, modifier = Modifier.testTag(AiSummaryTags.CLEAR)) {
                ThemeIcon(R.drawable.menu_icon_clear, stringResource(R.string.clear_all_analysis), tint = colors.onSurface)
            }
        }) {
            PagedLazyColumn(viewModel.list) { rows ->
                items(rows, key = { it.id }) { TaskCard(it, onOpen = { onOpen(it.id) }, onLong = { viewModel.requestDelete(it) }) }
            }
        }
        Box(Modifier.align(Alignment.BottomEnd).padding(24.dp)) {
            PeriodMenuButton(0, 0, onSelected = { s, e, l -> viewModel.create(l, s, e) }) { open ->
                ThemeFloatingActionButton(onClick = open, modifier = Modifier.testTag(AiSummaryTags.CREATE)) {
                    ThemeIcon(Icons.Filled.Add, stringResource(R.string.add), tint = colors.onPrimaryContainer)
                }
            }
        }
    }
    viewModel.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_analysis_task), stringResource(R.string.delete_analysis_task_message, it.title),
            viewModel::confirmDelete, viewModel::cancelDelete, cancelText = stringResource(R.string.cancel))
    }
    if (viewModel.confirmClear) {
        ConfirmSheet(stringResource(R.string.clear_all_analysis), stringResource(R.string.clear_all_analysis_message),
            viewModel::confirmClearAll, viewModel::cancelClear, cancelText = stringResource(R.string.cancel))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskCard(t: AnalysisTaskModel, onOpen: () -> Unit, onLong: () -> Unit) {
    val d = AnkioTheme.design
    val ctx = LocalContext.current
    val done = t.status == AnalysisTaskStatus.COMPLETED
    // 设计稿：卡片 = 标题/时间范围 + 右侧状态胶囊；进行中显示细进度条
    val (label, fg, bg) = when (t.status) {
        AnalysisTaskStatus.PENDING -> Triple(R.string.analysis_status_pending, d.colors.muted, d.colors.line)
        AnalysisTaskStatus.PROCESSING -> Triple(R.string.analysis_status_processing, d.colors.accent, d.colors.accentSoft)
        AnalysisTaskStatus.COMPLETED -> Triple(R.string.analysis_status_completed, d.colors.success, d.colors.successSoft)
        AnalysisTaskStatus.FAILED -> Triple(R.string.analysis_status_failed, d.colors.danger, d.colors.dangerSoft)
    }
    DesignCard(Modifier.fillMaxWidth().padding(horizontal = d.dimens.pageMargin, vertical = 5.dp)) {
        Column(
            Modifier.fillMaxWidth().testTag(AiSummaryTags.row(t.id))
                .combinedClickable(onClick = { if (done) onOpen() }, onLongClick = onLong).padding(d.dimens.cardPadding),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThemeText(t.title, d.type.rowTitle, d.colors.text, Modifier.weight(1f), maxLines = 1)
                StatusTag(stringResource(label), fg, bg, Modifier.testTag(AiSummaryTags.status(t.id)))
            }
            ThemeText(
                DateUtils.formatTimeRange(ctx, t.startTime, t.endTime) + " · " +
                    SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(t.createTime)),
                d.type.rowSub, d.colors.muted,
            )
            if (t.status == AnalysisTaskStatus.PROCESSING) {
                Box(Modifier.fillMaxWidth().padding(top = 6.dp).height(4.dp).clip(RoundedCornerShape(2.dp)).background(d.colors.line)) {
                    Box(Modifier.fillMaxWidth(t.progress / 100f).height(4.dp).background(d.colors.accent))
                }
            }
            if (t.status == AnalysisTaskStatus.FAILED && !t.errorMessage.isNullOrBlank()) {
                ThemeText(t.errorMessage!!, d.type.rowSub, d.colors.danger)
            }
        }
    }
}
