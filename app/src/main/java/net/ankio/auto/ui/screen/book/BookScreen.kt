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

package net.ankio.auto.ui.screen.book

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
import androidx.compose.material.icons.filled.Add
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
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.db.model.BookNameModel

object BookTags {
    const val ADD = "book_add"
    fun edit(id: Long) = "book_edit_$id"
    fun setDefault(id: Long) = "book_default_$id"
    fun delete(id: Long) = "book_delete_$id"
}

@Composable
fun BookScreen(viewModel: BookViewModel, onBack: () -> Unit, onEdit: (BookNameModel?) -> Unit) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    Box(Modifier.fillMaxSize()) {
        ListPage(stringResource(R.string.title_books), onBack) {
            if (viewModel.loaded && viewModel.books.isEmpty()) EmptyHint()
            else LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(viewModel.books, key = { it.id }) { book ->
                    ThemeCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                UrlIcon(book.icon, R.drawable.default_book, Modifier.size(48.dp))
                                Spacer(Modifier.width(12.dp))
                                ThemeText(book.name, text.title3, colors.onSurface)
                            }
                            Spacer(Modifier.size(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                ThemeSecondaryButton(onClick = { onEdit(book) }, text = stringResource(R.string.edit),
                                    modifier = Modifier.testTag(BookTags.edit(book.id)))
                                if (book.name != viewModel.defaultBook) {
                                    ThemeSecondaryButton(onClick = { viewModel.setDefault(book) },
                                        text = stringResource(R.string.set_default_book),
                                        modifier = Modifier.testTag(BookTags.setDefault(book.id)))
                                }
                                ThemeSecondaryButton(onClick = { viewModel.requestDelete(book) },
                                    text = stringResource(R.string.delete),
                                    modifier = Modifier.testTag(BookTags.delete(book.id)))
                            }
                        }
                    }
                }
            }
        }
        ThemeFloatingActionButton(onClick = { onEdit(null) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).testTag(BookTags.ADD)) {
            ThemeIcon(Icons.Filled.Add, stringResource(R.string.add), tint = colors.onPrimaryContainer)
        }
    }
    viewModel.pendingDelete?.let { b ->
        ConfirmSheet(
            title = stringResource(R.string.delete),
            message = stringResource(R.string.delete_book_message, b.name),
            onConfirm = viewModel::confirmDelete,
            onDismiss = viewModel::cancelDelete,
        )
    }
}
