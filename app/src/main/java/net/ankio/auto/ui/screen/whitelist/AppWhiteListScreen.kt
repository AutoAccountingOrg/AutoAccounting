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

package net.ankio.auto.ui.screen.whitelist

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
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.SearchField
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeCheckbox
import net.ankio.theme.compat.ThemeText

object WhiteListTags {
    const val INFO = "whitelist_info"
    fun row(pkg: String) = "whitelist_row_$pkg"
}

@Composable
fun AppWhiteListScreen(viewModel: AppWhiteListViewModel, onBack: () -> Unit) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    ListPage(stringResource(R.string.title_app_whitelist), onBack) {
        SearchField(viewModel.query, viewModel::onQuery)
        if (viewModel.loaded && viewModel.apps.isEmpty()) { EmptyHint(); return@ListPage }
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item {
                ThemeCard(Modifier.fillMaxWidth().testTag(WhiteListTags.INFO)) {
                    ThemeText(stringResource(R.string.whitelist_info), text.body2, colors.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp))
                }
            }
            items(viewModel.apps, key = { it.packageName }) { app ->
                val checked = app.packageName in viewModel.selected
                ThemeCard(Modifier.fillMaxWidth()) {
                    Row(
                        Modifier.fillMaxWidth().testTag(WhiteListTags.row(app.packageName))
                            .clickable { viewModel.toggle(app) }.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val icon = remember(app.packageName) { viewModel.icon(app.packageName) }
                        AsyncImage(icon, null, Modifier.size(40.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            ThemeText(app.name.ifEmpty { app.packageName }, text.title3, colors.onSurface)
                            ThemeText(app.packageName, text.footnote1, colors.onSurfaceVariant)
                            if (app.versionName.isNotEmpty()) ThemeText(app.versionName, text.footnote1, colors.onSurfaceVariant)
                        }
                        ThemeCheckbox(checked, { viewModel.toggle(app) })
                    }
                }
            }
        }
    }
}
