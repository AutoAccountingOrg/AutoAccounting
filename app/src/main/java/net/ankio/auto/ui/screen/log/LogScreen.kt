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

package net.ankio.auto.ui.screen.log

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import net.ankio.auto.ui.screen.common.RowDivider
import net.ankio.auto.ui.screen.common.StatusTag
import net.ankio.auto.ui.screen.common.DesignChip
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.FilterDropdown
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.PagedLazyColumn
import net.ankio.auto.utils.DateUtils
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeHorizontalDivider
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.LogLevel
import org.ezbook.server.db.model.LogModel

object LogTags {
    const val CLEAR = "log_clear"
    const val SHARE = "log_share"
    fun row(id: Int) = "log_row_$id"
    fun level(name: String) = "log_level_$name"
}

@Composable
fun LogScreen(
    viewModel: LogViewModel,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onCopy: (String) -> Unit,
    appName: (String) -> String = { it },
) {
    val colors = AnkioTheme.colorScheme
    val all = stringResource(R.string.filter_type_all)
    Box(Modifier.fillMaxSize()) {
        ListPage(stringResource(R.string.title_log), onBack, actions = {
            ThemeIconButton(onClick = viewModel::requestClear, modifier = Modifier.testTag(LogTags.CLEAR)) {
                ThemeIcon(R.drawable.menu_icon_clear, stringResource(R.string.item_clear), tint = colors.onSurface)
            }
        }) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterDropdown(
                    label = viewModel.appFilter.ifEmpty { all }.substringAfterLast("."),
                    options = listOf(all to "") + viewModel.apps.map { it.substringAfterLast(".") to it },
                    onSelect = { _, v -> viewModel.filterApp(v) },
                    onOpen = viewModel::loadApps,
                )
            }
            // 设计稿：级别为胶囊筛选
            val levels = listOf(
                all to null,
                stringResource(R.string.log_level_debug) to LogLevel.DEBUG,
                stringResource(R.string.log_level_info) to LogLevel.INFO,
                stringResource(R.string.log_level_warn) to LogLevel.WARN,
                stringResource(R.string.log_level_error) to LogLevel.ERROR,
            )
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                levels.forEach { (label, lv) ->
                    DesignChip(label, viewModel.levelFilter == lv, LogTags.level(lv?.name ?: "all")) { viewModel.filterLevel(lv) }
                }
            }
            Spacer(Modifier.height(8.dp))
            PagedLazyColumn(viewModel.list, empty = { EmptyHint(title = stringResource(R.string.empty_log_title), hint = stringResource(R.string.empty_log_hint)) }) { rows ->
                items(rows, key = { it.id }) { LogRow(it, appName, onCopy) }
            }
        }
        ThemeFloatingActionButton(onClick = onShare,
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).testTag(LogTags.SHARE)) {
            ThemeIcon(Icons.Filled.Share, stringResource(R.string.share_file), tint = colors.onPrimaryContainer)
        }
    }
    if (viewModel.confirmClear) {
        ConfirmSheet(stringResource(R.string.delete_data), stringResource(R.string.delete_msg),
            viewModel::clear, viewModel::cancelClear,
            confirmText = stringResource(R.string.sure_msg), cancelText = stringResource(R.string.cancel_msg))
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LogRow(log: LogModel, appName: (String) -> String, onCopy: (String) -> Unit) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    val color = colorResource(when (log.level) {
        LogLevel.DEBUG -> R.color.log_debug
        LogLevel.FATAL -> R.color.log_error
        LogLevel.INFO -> R.color.log_info
        LogLevel.WARN -> R.color.log_warning
        LogLevel.ERROR -> R.color.log_error
    })
    val app = remember(log.app) { appName(log.app) }
    val d = AnkioTheme.design
    Column(
        Modifier.fillMaxWidth().testTag(LogTags.row(log.id)).combinedClickable(onClick = {}, onLongClick = { onCopy(log.message) })
            .padding(horizontal = d.dimens.pageMargin),
    ) {
        Column(Modifier.padding(vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusTag(log.level.name, color, color.copy(alpha = 0.14f))
                ThemeText(DateUtils.stampToDate(log.time, "MM-dd HH:mm:ss"), d.type.caption, d.colors.muted)
                ThemeText(if (log.location.isNotEmpty()) "$app ${log.location}" else app, d.type.caption, d.colors.muted,
                    Modifier.weight(1f), maxLines = 1)
            }
            ThemeText(truncateLog(log.message), d.type.rowSub, d.colors.text)
        }
        RowDivider(start = 0.dp)
    }
}
