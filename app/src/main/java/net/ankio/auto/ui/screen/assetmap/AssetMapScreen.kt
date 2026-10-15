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

package net.ankio.auto.ui.screen.assetmap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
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
import net.ankio.auto.ui.screen.common.AssetIconByName
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.PagedLazyColumn
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.db.model.AssetsMapModel

object AssetMapTags {
    const val ADD = "asset_map_add"
    const val REAPPLY = "asset_map_reapply"
    fun row(id: Long) = "asset_map_row_$id"
    fun up(id: Long) = "asset_map_up_$id"
    fun down(id: Long) = "asset_map_down_$id"
    fun delete(id: Long) = "asset_map_delete_$id"
}

@Composable
fun AssetMapScreen(vm: AssetMapViewModel, onBack: () -> Unit, onEdit: (AssetsMapModel?) -> Unit) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    Box(Modifier.fillMaxSize()) {
        ListPage(stringResource(R.string.title_map), onBack, actions = {
            ThemeIconButton(onClick = vm::requestReapply, enabled = !vm.reapplying, modifier = Modifier.testTag(AssetMapTags.REAPPLY)) {
                ThemeIcon(R.drawable.icon_restart, stringResource(R.string.reapply_asset_mapping), tint = colors.onSurface)
            }
        }) {
            Column {
                if (vm.reapplying) ThemeLinearProgressIndicator(Modifier.fillMaxWidth())
                PagedLazyColumn(vm.list) { rows ->
                    itemsIndexed(rows, key = { _, it -> it.id }) { i, item ->
                        ThemeCard(Modifier.fillMaxWidth()) {
                            Row(
                                Modifier.fillMaxWidth().testTag(AssetMapTags.row(item.id))
                                    .clickable { onEdit(item) }.padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    ThemeText(item.name, text.body1, colors.onSurface)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        AssetIconByName(item.mapName)
                                        Spacer(Modifier.width(8.dp))
                                        ThemeText(item.mapName, text.body2, colors.primary)
                                        if (item.regex) { Spacer(Modifier.width(8.dp)); TagChip(stringResource(R.string.regexLabel)) }
                                    }
                                }
                                ThemeIconButton(onClick = { vm.move(i, -1) }, enabled = i > 0, modifier = Modifier.testTag(AssetMapTags.up(item.id))) {
                                    ThemeIcon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.a11y_move_up), tint = colors.onSurfaceVariant)
                                }
                                ThemeIconButton(onClick = { vm.move(i, 1) }, enabled = i < rows.lastIndex, modifier = Modifier.testTag(AssetMapTags.down(item.id))) {
                                    ThemeIcon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.a11y_move_down), tint = colors.onSurfaceVariant)
                                }
                                ThemeIconButton(onClick = { vm.requestDelete(item) }, modifier = Modifier.testTag(AssetMapTags.delete(item.id))) {
                                    ThemeIcon(R.drawable.icon_delete, stringResource(R.string.delete), tint = colors.error)
                                }
                            }
                        }
                    }
                }
            }
        }
        ThemeFloatingActionButton(onClick = { onEdit(null) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).testTag(AssetMapTags.ADD)) {
            ThemeIcon(Icons.Filled.Add, stringResource(R.string.add), tint = colors.onPrimaryContainer)
        }
    }
    vm.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_title), stringResource(R.string.delete_message, it.name), vm::confirmDelete, vm::cancelDelete)
    }
    if (vm.confirmReapply) {
        ConfirmSheet(stringResource(R.string.reapply_confirm_title), stringResource(R.string.reapply_confirm_message), vm::reapply, vm::cancelReapply)
    }
}
