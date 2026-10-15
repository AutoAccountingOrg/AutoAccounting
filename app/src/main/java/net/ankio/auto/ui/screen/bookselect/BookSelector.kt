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
package net.ankio.auto.ui.screen.bookselect

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.book.sortBooks
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BookNameModel

object BookSelectorTags {
    const val TITLE = "booksel_title"
    fun row(id: Long) = "booksel:$id"
    fun income(id: Long) = "booksel_in:$id"
    fun expend(id: Long) = "booksel_out:$id"
}

/** 账本选择器状态：默认账本置顶（与账本页一致） */
class BookSelectorState(private val load: suspend () -> List<BookNameModel>, private val defaultBook: () -> String) {
    var loading by mutableStateOf(true); private set
    var books by mutableStateOf<List<BookNameModel>>(emptyList()); private set

    suspend fun refresh() {
        loading = true
        books = sortBooks(runCatching { load() }.getOrDefault(emptyList()), defaultBook())
        loading = false
    }
}

/**
 * showType=true：每行显示 收入/支出 按钮，回调对应类型；
 * 否则点击整行，类型固定为支出（与旧适配器一致）。
 */
@Composable
fun BookSelectorList(state: BookSelectorState, showType: Boolean, title: String? = null, onSelect: (BookNameModel, BillType) -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    if (title != null) ThemeText(title, t.title3, c.onSurface, Modifier.fillMaxWidth().testTag(BookSelectorTags.TITLE).padding(bottom = 8.dp))
    if (state.loading) { ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth()); return }
    if (state.books.isEmpty()) { EmptyHint(); return }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
        items(state.books, key = { it.id }) { b ->
            val rowMod = Modifier.fillMaxWidth().testTag(BookSelectorTags.row(b.id))
                .let { if (showType) it else it.clickable { onSelect(b, BillType.Expend) } }
                .padding(vertical = 10.dp, horizontal = 4.dp)
            Row(rowMod, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                UrlIcon(b.icon, R.drawable.default_book, Modifier.size(40.dp))
                ThemeText(b.name, t.body1, c.onSurface, Modifier.weight(1f))
                if (showType) {
                    ThemeSecondaryButton(onClick = { onSelect(b, BillType.Income) }, text = stringResource(R.string.float_income),
                        modifier = Modifier.testTag(BookSelectorTags.income(b.id)))
                    ThemeSecondaryButton(onClick = { onSelect(b, BillType.Expend) }, text = stringResource(R.string.float_expend),
                        modifier = Modifier.testTag(BookSelectorTags.expend(b.id)))
                }
            }
        }
    }
}
