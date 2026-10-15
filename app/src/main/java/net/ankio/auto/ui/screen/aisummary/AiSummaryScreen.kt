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
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    val ctx = LocalContext.current
    val done = t.status == AnalysisTaskStatus.COMPLETED
    val (icon, label, tint) = when (t.status) {
        AnalysisTaskStatus.PENDING -> Triple(R.drawable.ic_auto_schedule, R.string.analysis_status_pending, colors.onSurfaceVariant)
        AnalysisTaskStatus.PROCESSING -> Triple(R.drawable.ic_autorenew, R.string.analysis_status_processing, colors.primary)
        AnalysisTaskStatus.COMPLETED -> Triple(R.drawable.ic_check_circle, R.string.analysis_status_completed, colors.primary)
        AnalysisTaskStatus.FAILED -> Triple(R.drawable.ic_error, R.string.analysis_status_failed, colors.error)
    }
    ThemeCard(Modifier.fillMaxWidth().alpha(if (done) 1f else 0.7f)) {
        Column(
            Modifier.fillMaxWidth().testTag(AiSummaryTags.row(t.id))
                .combinedClickable(onClick = { if (done) onOpen() }, onLongClick = onLong).padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    ThemeText(t.title, text.title3, colors.onSurface)
                    ThemeText(DateUtils.formatTimeRange(ctx, t.startTime, t.endTime), text.body2, colors.onSurfaceVariant)
                }
                ThemeIcon(icon, null, Modifier.size(16.dp), tint = tint)
                Spacer(Modifier.width(4.dp))
                ThemeText(stringResource(label), text.footnote1, tint)
            }
            ThemeText(SimpleDateFormat("MM-dd HH:mm", Locale.getDefault()).format(Date(t.createTime)),
                text.footnote1, colors.onSurfaceVariant)
            if (t.status == AnalysisTaskStatus.PROCESSING) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeLinearProgressIndicator(Modifier.weight(1f), progress = t.progress / 100f)
                    Spacer(Modifier.width(8.dp))
                    ThemeText(stringResource(R.string.percentage_format, t.progress), text.footnote1, colors.primary)
                }
            }
            if (t.status == AnalysisTaskStatus.FAILED && !t.errorMessage.isNullOrBlank()) {
                ThemeText(t.errorMessage!!, text.body2, colors.error)
            }
        }
    }
}
