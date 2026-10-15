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

package net.ankio.auto.ui.screen.categoryedit

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.auto.ui.screen.common.CategoryUrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField

object CategoryEditTags {
    const val NAME = "categoryEdit:name"
    const val SEARCH = "categoryEdit:search"
    const val SAVE = "categoryEdit:save"
    fun icon(i: Int) = "categoryEdit:icon:$i"
}

@Composable
fun CategoryEditScreen(vm: CategoryEditViewModel, onBack: () -> Unit) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    ListPage(stringResource(if (vm.isEditing) R.string.edit_category else R.string.add_category), onBack) {
        Column(Modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeCard(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CategoryUrlIcon(vm.selected?.icon, Modifier.size(48.dp))
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        ThemeText(stringResource(R.string.book_info_label) + "：" + vm.args.bookName, text.body2, colors.onSurfaceVariant)
                        ThemeText(
                            stringResource(R.string.parent_category_label) + "：" +
                                if (vm.args.parentId == "-1") stringResource(R.string.no_parent_category) else vm.args.parentName,
                            text.body2, colors.onSurfaceVariant,
                        )
                    }
                }
            }
            ThemeTextField(vm.name, vm::updateName, Modifier.fillMaxWidth().testTag(CategoryEditTags.NAME),
                label = stringResource(R.string.category_name_hint))
            ThemeTextField(vm.query, vm::updateQuery, Modifier.fillMaxWidth().testTag(CategoryEditTags.SEARCH),
                placeholder = stringResource(R.string.search_icon_hint))
            LazyVerticalGrid(
                GridCells.Fixed(5), Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                val list = vm.visibleIcons
                items(list.size) { i ->
                    val icon = list[i]
                    val sel = vm.selected?.icon == icon.icon && vm.selected?.name == icon.name
                    val shape = RoundedCornerShape(12.dp)
                    Column(
                        Modifier.clip(shape)
                            .background(if (sel) colors.primaryContainer else colors.surfaceContainer)
                            .then(if (sel) Modifier.border(1.5.dp, colors.primary, shape) else Modifier)
                            .testTag(CategoryEditTags.icon(i))
                            .clickable { vm.selectIcon(icon) }
                            .padding(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        CategoryUrlIcon(icon.icon, Modifier.size(32.dp))
                        ThemeText(icon.name.orEmpty(), text.body2, colors.onSurface)
                    }
                }
            }
            ThemePrimaryButton(
                onClick = vm::save,
                text = stringResource(if (vm.isEditing) R.string.btn_save else R.string.btn_create),
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp).testTag(CategoryEditTags.SAVE),
                enabled = vm.loaded,
            )
        }
    }
}
