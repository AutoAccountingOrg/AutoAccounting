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

package net.ankio.auto.ui.screen.bill

import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import androidx.compose.ui.Alignment
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import net.ankio.auto.ui.screen.common.SectionLabel
import net.ankio.auto.ui.screen.common.RowDivider
import net.ankio.auto.ui.screen.common.DesignChip
import net.ankio.auto.ui.screen.common.DesignCard
import net.ankio.auto.ui.screen.common.BillRow
import net.ankio.auto.ui.screen.common.BillRowPrefs
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.FilterDropdown
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.SearchField
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.settings.ThemeSectionHeader
import org.ezbook.server.constant.BillState
import org.ezbook.server.db.model.BillInfoModel

object BillTags {
    const val SEARCH = "bill:search"
    const val SYNC = "bill:sync"
    const val CLEAR = "bill:clear"
    fun chip(key: String) = "bill:chip:$key"
}

/** 月份筛选的两种动作 */
enum class TimeFilter { MONTH, ALL }

@Composable
fun BillScreen(
    vm: BillViewModel,
    onBack: (() -> Unit)?,
    onEdit: (BillInfoModel) -> Unit,
    onMore: (BillInfoModel) -> Unit,
    onPickMonth: () -> Unit,
    onSync: () -> Unit,
    prefs: BillRowPrefs = BillRowPrefs(),
) {
    val colors = AnkioTheme.colorScheme
    ListPage(stringResource(R.string.title_order), onBack, actions = {
        ThemeIconButton(onClick = { if (vm.searching) vm.closeSearch() else vm.openSearch() }, modifier = Modifier.testTag(BillTags.SEARCH)) {
            if (vm.searching) ThemeIcon(Icons.Filled.Close, stringResource(R.string.close), tint = colors.onSurface)
            else ThemeIcon(R.drawable.menu_icon_search, stringResource(R.string.item_search), tint = colors.onSurface)
        }
        ThemeIconButton(onClick = onSync, modifier = Modifier.testTag(BillTags.SYNC)) {
            ThemeIcon(R.drawable.ic_sync2, stringResource(R.string.item_sync), tint = colors.onSurface)
        }
        ThemeIconButton(onClick = vm::requestClear, modifier = Modifier.testTag(BillTags.CLEAR)) {
            ThemeIcon(R.drawable.menu_icon_clear, stringResource(R.string.item_clear), tint = colors.onSurface)
        }
    }) {
        if (vm.searching) SearchField(vm.keyword, vm::search)
        // 设计稿：胶囊筛选（月份 / 全部时间 + 同步状态）
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            val m = vm.month
            DesignChip(m?.let { monthLabel(it.first, it.second) } ?: stringResource(R.string.filter_time_month), m != null, BillTags.chip("month")) { onPickMonth() }
            DesignChip(stringResource(R.string.filter_time_all), m == null, BillTags.chip("allTime")) { vm.selectAllTime() }
            val states = listOf(
                stringResource(R.string.item_synced) to BillState.Synced,
                stringResource(R.string.item_wait_sync) to BillState.Edited,
                stringResource(R.string.item_wait_edit) to BillState.Wait2Edit,
            )
            states.forEach { (label, st) ->
                DesignChip(label, vm.state == st, BillTags.chip(st.name)) { vm.selectState(if (vm.state == st) null else st) }
            }
        }
        if (vm.loaded && vm.groups.isEmpty()) EmptyHint(
            title = stringResource(R.string.empty_bill_title), hint = stringResource(R.string.empty_bill_hint),
            icon = androidx.compose.material.icons.Icons.Outlined.ReceiptLong,
        )
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // 设计稿：按日期分组，每天一张卡片，行间细分隔线
            vm.groups.forEach { g ->
                item(key = "h_" + g.date) { Box(Modifier.padding(top = 8.dp)) { SectionLabel(g.date) } }
                item(key = "g_" + g.date) {
                    DesignCard {
                        g.bills.forEachIndexed { i, b ->
                            if (i > 0) RowDivider(start = 66.dp)
                            BillRow(b, onClick = { onEdit(b) }, onLongClick = { vm.requestDelete(b) }, onMore = { onMore(b) }, prefs = prefs, container = false)
                        }
                    }
                }
            }
        }
    }
    vm.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_title), stringResource(R.string.delete_bill_message), vm::confirmDeletePending, vm::cancelDelete)
    }
    if (vm.confirmClear) {
        ConfirmSheet(stringResource(R.string.delete_data), stringResource(R.string.delete_msg), vm::clearAll, vm::cancelClear)
    }
}
