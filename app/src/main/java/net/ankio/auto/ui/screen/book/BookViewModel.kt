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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.BookNameAPI
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.db.model.BookNameModel

interface BookRepository {
    suspend fun list(): List<BookNameModel>
    suspend fun delete(id: Long)
    var defaultBook: String

    object Default : BookRepository {
        override suspend fun list() = BookNameAPI.list()
        override suspend fun delete(id: Long) { BookNameAPI.delete(id) }
        override var defaultBook: String
            get() = PrefManager.defaultBook
            set(v) { PrefManager.defaultBook = v }
    }
}

/** 默认账本置顶，其余按 id 倒序（与旧 BookComponent 一致） */
fun sortBooks(books: List<BookNameModel>, defaultName: String): List<BookNameModel> =
    books.sortedWith(compareByDescending<BookNameModel> { if (it.name == defaultName) 1 else 0 }.thenBy { -it.id })

class BookViewModel(
    private val repo: BookRepository = BookRepository.Default,
    private val notify: (Int) -> Unit = {},
) : ViewModel() {

    var books by mutableStateOf<List<BookNameModel>>(emptyList())
        private set
    var defaultBook by mutableStateOf(repo.defaultBook)
        private set
    var loaded by mutableStateOf(false)
        private set
    var error by mutableStateOf(false)
        private set
    var pendingDelete by mutableStateOf<BookNameModel?>(null)
        private set

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            runCatching { repo.list() }
                .onSuccess { books = sortBooks(it, repo.defaultBook); error = false }
                .onFailure { error = true }
            loaded = true
        }
    }

    fun setDefault(book: BookNameModel) {
        repo.defaultBook = book.name
        defaultBook = book.name
        notify(R.string.set_default_book_success)
        books = sortBooks(books, book.name)
    }

    fun requestDelete(book: BookNameModel) { pendingDelete = book }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDelete() {
        val b = pendingDelete ?: return
        pendingDelete = null
        viewModelScope.launch {
            repo.delete(b.id)
            notify(R.string.delete_book_success)
            refresh()
        }
    }
}
