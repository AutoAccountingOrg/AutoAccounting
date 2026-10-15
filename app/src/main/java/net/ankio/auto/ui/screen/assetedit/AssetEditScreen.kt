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

package net.ankio.auto.ui.screen.assetedit

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.asset.assetTypeName
import net.ankio.auto.ui.screen.common.FilterDropdown
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField
import org.ezbook.server.constant.Currency

object AssetEditTags {
    const val NAME = "assetEdit:name"
    const val SEARCH = "assetEdit:search"
    const val SAVE = "assetEdit:save"
    fun icon(i: Int) = "assetEdit:icon:$i"
}

@Composable
fun AssetEditScreen(vm: AssetEditViewModel, onBack: () -> Unit, showCurrency: Boolean = true) {
    val c = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    val ctx = LocalContext.current
    ListPage(stringResource(if (vm.isEditing) R.string.edit_asset else R.string.add_asset), onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                UrlIcon(vm.selected?.icon, R.drawable.default_asset, Modifier.size(48.dp))
                FilterDropdown(stringResource(R.string.asset_type_label) + "：" + stringResource(assetTypeName(vm.type)),
                    vm.types.map { ctx.getString(assetTypeName(it)) to it }, { _, t -> vm.updateType(t) })
                if (showCurrency) FilterDropdown(vm.currency.name(ctx),
                    Currency.entries.map { it.name(ctx) to it }, { _, v -> vm.updateCurrency(v) })
            }
            ThemeTextField(vm.name, vm::updateName, Modifier.fillMaxWidth().testTag(AssetEditTags.NAME), label = stringResource(R.string.asset_name_hint))
            ThemeTextField(vm.query, vm::updateQuery, Modifier.fillMaxWidth().testTag(AssetEditTags.SEARCH), placeholder = stringResource(R.string.search_icon_hint))
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                itemsIndexed(vm.visibleIcons) { i, icon ->
                    val sel = vm.selected?.icon == icon.icon && vm.selected?.name == icon.name
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                            .background(if (sel) c.primaryContainer else c.surfaceContainer)
                            .testTag(AssetEditTags.icon(i)).clickable { vm.selectIcon(icon) }.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        UrlIcon(icon.icon, R.drawable.default_asset, Modifier.size(28.dp))
                        Spacer(Modifier.width(12.dp))
                        ThemeText(icon.name, text.body1, if (sel) c.onPrimaryContainer else c.onSurface)
                    }
                }
            }
            ThemePrimaryButton(onClick = vm::save, text = stringResource(if (vm.isEditing) R.string.btn_save else R.string.btn_create),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).testTag(AssetEditTags.SAVE), enabled = vm.loaded)
        }
    }
}
