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

package net.ankio.auto.ui.screen.pagesig

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTopAppBar
import net.ankio.theme.sheet.ThemeBottomSheet

object PageSignaturesTags {
    const val EMPTY = "page_sig_empty"
    const val CONFIRM = "page_sig_confirm"
    fun row(key: String) = "page_sig_row_$key"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun PageSignaturesScreen(viewModel: PageSignaturesViewModel, onBack: () -> Unit) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    Column(Modifier.fillMaxSize()) {
        ThemeTopAppBar(
            title = stringResource(R.string.setting_page_signatures),
            navigationIcon = {
                ThemeIconButton(onClick = onBack) {
                    ThemeIcon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.a11y_back), tint = colors.onSurface)
                }
            },
        )
        if (viewModel.rows.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                ThemeText(
                    stringResource(R.string.page_signatures_empty), text.body2, colors.onSurfaceVariant,
                    modifier = Modifier.testTag(PageSignaturesTags.EMPTY),
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(viewModel.rows, key = { it.signature.key() }) { row ->
                    ThemeCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .testTag(PageSignaturesTags.row(row.signature.key()))
                                .combinedClickable(onClick = {}, onLongClick = { viewModel.requestDelete(row) })
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            AsyncImage(model = row.icon, contentDescription = null, modifier = Modifier.size(40.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                ThemeText(row.appName, text.title3, colors.onSurface)
                                ThemeText(row.activity, text.body2, colors.onSurfaceVariant)
                                row.fingerprint?.let { ThemeText(it, text.footnote1, colors.onSurfaceVariant) }
                            }
                        }
                    }
                }
            }
        }
    }

    viewModel.pendingDelete?.let { row ->
        ThemeBottomSheet(onDismissRequest = viewModel::cancelDelete) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeText(stringResource(R.string.delete_data), text.title2, colors.onSurface)
                ThemeText(stringResource(R.string.ocr_delete_page_confirm, row.appName), text.body1, colors.onSurface)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ThemeSecondaryButton(
                        onClick = viewModel::cancelDelete,
                        text = stringResource(R.string.cancel_msg),
                        modifier = Modifier.weight(1f),
                    )
                    ThemePrimaryButton(
                        onClick = viewModel::confirmDelete,
                        text = stringResource(R.string.sure_msg),
                        modifier = Modifier.weight(1f).testTag(PageSignaturesTags.CONFIRM),
                    )
                }
            }
        }
    }
}
