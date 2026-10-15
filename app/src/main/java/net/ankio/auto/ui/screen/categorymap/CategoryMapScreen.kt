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

package net.ankio.auto.ui.screen.categorymap

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.CategoryIconByName
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.PagedLazyColumn
import net.ankio.auto.ui.screen.common.SearchField
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.db.model.CategoryMapModel

object CategoryMapTags { fun row(id: Long) = "category_map_row_$id" }

@Composable
fun CategoryMapScreen(
    viewModel: CategoryMapViewModel,
    onBack: () -> Unit,
    onEdit: (CategoryMapModel) -> Unit,
) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    ListPage(stringResource(R.string.title_category_map), onBack) {
        SearchField(viewModel.search, viewModel::onSearch)
        PagedLazyColumn(viewModel.list) { rows ->
            items(rows, key = { it.id }) { item ->
                ThemeCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().testTag(CategoryMapTags.row(item.id))
                            .clickable { onEdit(item) }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ThemeText(item.name, text.body1, colors.onSurface, modifier = Modifier.weight(1f))
                        ThemeText("→", text.body1, colors.onSurfaceVariant)
                        Spacer(Modifier.width(12.dp))
                        CategoryIconByName(item.mapName)
                        Spacer(Modifier.width(8.dp))
                        ThemeText(item.mapName, text.body1, colors.primary)
                    }
                }
            }
        }
    }
}
