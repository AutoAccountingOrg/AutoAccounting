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

package net.ankio.auto.ui.screen.asset

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.AssetsType

object AssetTags {
    const val ADD = "asset:add"
    fun filter(t: AssetsType?) = "asset:filter:${t?.name ?: "ALL"}"
    fun row(id: Long) = "asset:row:$id"
    fun up(id: Long) = "asset:up:$id"
    fun down(id: Long) = "asset:down:$id"
    fun delete(id: Long) = "asset:delete:$id"
}

@Composable
fun AssetScreen(vm: AssetViewModel, onBack: () -> Unit, showCurrency: Boolean = false, onEdit: (Long) -> Unit) {
    val c = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    Box(Modifier.fillMaxSize()) {
        ListPage(stringResource(R.string.title_assets), onBack) {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                (listOf<AssetsType?>(null) + AssetsType.entries).forEach { t ->
                    TagChip(stringResource(t?.let(::assetTypeName) ?: R.string.filter_type_all),
                        Modifier.testTag(AssetTags.filter(t)), selected = vm.type == t, onClick = { vm.filter(t) })
                }
            }
            if (vm.loaded && vm.items.isEmpty()) EmptyHint()
            else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(vm.items, key = { _, a -> a.id }) { i, a ->
                    ThemeCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().testTag(AssetTags.row(a.id)).clickable { onEdit(a.id) }
                            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            UrlIcon(a.icon, R.drawable.default_asset, Modifier.size(36.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                ThemeText(a.name, text.body1, c.onSurface)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    ThemeText(stringResource(assetTypeName(a.type)), text.body2, c.primary)
                                    if (showCurrency) ThemeText(a.currency.name, text.body2, c.onSurfaceVariant)
                                }
                            }
                            ThemeIconButton(onClick = { vm.move(i, -1) }, enabled = canMove(vm.items, i, i - 1), modifier = Modifier.testTag(AssetTags.up(a.id))) {
                                ThemeIcon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.a11y_move_up), tint = c.onSurfaceVariant)
                            }
                            ThemeIconButton(onClick = { vm.move(i, 1) }, enabled = canMove(vm.items, i, i + 1), modifier = Modifier.testTag(AssetTags.down(a.id))) {
                                ThemeIcon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.a11y_move_down), tint = c.onSurfaceVariant)
                            }
                            ThemeIconButton(onClick = { vm.requestDelete(a) }, modifier = Modifier.testTag(AssetTags.delete(a.id))) {
                                ThemeIcon(R.drawable.icon_delete, stringResource(R.string.delete), tint = c.error)
                            }
                        }
                    }
                }
            }
        }
        ThemeFloatingActionButton(onClick = { onEdit(0) }, modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).testTag(AssetTags.ADD)) {
            ThemeIcon(Icons.Filled.Add, stringResource(R.string.add), tint = c.onPrimaryContainer)
        }
    }
    vm.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_asset), stringResource(R.string.delete_asset_message, it.name), vm::confirmDelete, vm::cancelDelete)
    }
}
