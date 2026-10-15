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

package net.ankio.auto.ui.screen.data

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.FilterDropdown
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.PagedLazyColumn
import net.ankio.auto.ui.screen.common.SearchField
import net.ankio.auto.utils.DateUtils
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.DataType
import org.ezbook.server.db.model.AppDataModel

object DataTags {
    const val SEARCH = "data:search"
    const val CLEAR = "data:clear"
    fun row(id: Long) = "data:row:$id"
    fun content(id: Long) = "data:content:$id"
    fun test(id: Long) = "data:test:$id"
    fun create(id: Long) = "data:create:$id"
    fun upload(id: Long) = "data:upload:$id"
}

/** 数据行上的操作 */
interface DataActions {
    fun test(item: AppDataModel)
    fun content(item: AppDataModel)
    fun image(item: AppDataModel)
    fun createRule(item: AppDataModel)
    fun upload(item: AppDataModel)
}

/** 应用名与图标的解析（宿主注入，测试时可返回 null） */
data class AppLabel(val name: String, val icon: ImageBitmap?)

@Composable
fun DataScreen(
    vm: DataViewModel,
    actions: DataActions,
    appLabel: (String) -> AppLabel? = { null },
    onBack: (() -> Unit)? = null,
) {
    val c = AnkioTheme.colorScheme
    ListPage(stringResource(R.string.title_data), onBack, actions = {
        ThemeIconButton(onClick = { if (vm.searching) vm.closeSearch() else vm.openSearch() }, modifier = Modifier.testTag(DataTags.SEARCH)) {
            if (vm.searching) ThemeIcon(Icons.Filled.Close, stringResource(R.string.close), tint = c.onSurface)
            else ThemeIcon(R.drawable.menu_icon_search, stringResource(R.string.item_search), tint = c.onSurface)
        }
        ThemeIconButton(onClick = vm::requestClear, modifier = Modifier.testTag(DataTags.CLEAR)) {
            ThemeIcon(R.drawable.menu_icon_clear, stringResource(R.string.item_clear), tint = c.onSurface)
        }
    }) {
        if (vm.searching) SearchField(vm.search, vm::onSearch)
        val typeLabels = stringArrayResource(R.array.rule_type_options)
        val matchLabels = stringArrayResource(R.array.match_options)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterDropdown(
                label = if (vm.app.isEmpty()) typeLabels[0] else vm.apps[vm.app] ?: vm.app,
                options = listOf(typeLabels[0] to "") + vm.apps.map { (pkg, name) -> name to pkg },
                onSelect = { _, v -> vm.filterApp(v) },
                onOpen = vm::loadApps,
            )
            val types = listOf<DataType?>(null, DataType.NOTICE, DataType.DATA, DataType.OCR)
            FilterDropdown(typeLabels[types.indexOf(vm.type)], types.mapIndexed { i, t -> typeLabels[i] to t }, { _, t -> vm.filterType(t) })
            val matches = listOf<Boolean?>(null, true, false)
            FilterDropdown(matchLabels[matches.indexOf(vm.match)], matches.mapIndexed { i, m -> matchLabels[i] to m }, { _, m -> vm.filterMatch(m) })
        }
        PagedLazyColumn(vm.list) { rows ->
            items(rows, key = { it.id }) { item -> DataRow(item, appLabel(item.app), actions, onLongClick = { vm.requestDelete(item) }) }
        }
    }
    vm.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_title), stringResource(R.string.delete_data_message), vm::confirmDelete, vm::cancelDelete)
    }
    if (vm.confirmClear) {
        ConfirmSheet(stringResource(R.string.delete_data), stringResource(R.string.delete_msg), vm::clearAll, vm::cancelClear)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DataRow(item: AppDataModel, label: AppLabel?, actions: DataActions, onLongClick: () -> Unit) {
    val c = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    ThemeCard(Modifier.fillMaxWidth()) {
        Column(Modifier.fillMaxWidth().testTag(DataTags.row(item.id)).combinedClickable(onClick = {}, onLongClick = onLongClick).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                val icon = label?.icon
                if (icon != null) Image(icon, null, Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)))
                else Box(Modifier.size(28.dp).clip(RoundedCornerShape(6.dp)).background(c.surfaceContainerHigh))
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    ThemeText(label?.name ?: item.app, text.body1, c.onSurface)
                    ThemeText(DateUtils.stampToDate(item.time), text.body2, c.onSurfaceVariant)
                }
                ThemeText(stringResource(when (item.type) {
                    DataType.NOTICE -> R.string.data_type_notice
                    DataType.DATA -> R.string.data_type_app
                    DataType.OCR -> R.string.data_type_ocr
                }), text.body2, c.onPrimary,
                    Modifier.clip(RoundedCornerShape(4.dp)).background(c.primary).padding(horizontal = 6.dp, vertical = 2.dp))
            }
            if (item.image.isNotBlank()) {
                AsyncImage(item.image, null, Modifier.fillMaxWidth().heightIn(max = 160.dp).clip(RoundedCornerShape(8.dp))
                    .testTag(DataTags.content(item.id)).clickable { actions.image(item) }, contentScale = ContentScale.Fit)
            } else {
                ThemeText(item.data.take(300), text.body2, c.onSurface,
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(c.surfaceContainerHigh)
                        .testTag(DataTags.content(item.id)).clickable { actions.content(item) }.padding(8.dp))
            }
            if (item.isMatched()) ThemeText(extractRuleName(item.rule), text.body2, c.primary)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End)) {
                ActionText(R.string.btn_create_rule, DataTags.create(item.id)) { actions.createRule(item) }
                ActionText(if (item.hasValidMatch()) R.string.btn_upload_feedback else R.string.btn_upload_adapter, DataTags.upload(item.id)) { actions.upload(item) }
                ActionText(R.string.btn_test_rule, DataTags.test(item.id)) { actions.test(item) }
            }
        }
    }
}

@Composable
private fun ActionText(res: Int, tag: String, onClick: () -> Unit) {
    ThemeText(stringResource(res), AnkioTheme.textStyles.body2, AnkioTheme.colorScheme.primary,
        Modifier.clip(RoundedCornerShape(8.dp)).testTag(tag).clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 6.dp))
}
