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

package net.ankio.auto.ui.screen.bookedit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.BookNameAPI
import org.ezbook.server.db.model.BookNameModel
import org.ezbook.server.tools.runCatchingExceptCancel

interface BookEditRepository {
    suspend fun add(book: BookNameModel)
    suspend fun update(book: BookNameModel)

    object Default : BookEditRepository {
        override suspend fun add(book: BookNameModel) { BookNameAPI.add(book) }
        override suspend fun update(book: BookNameModel) { BookNameAPI.update(book) }
    }
}

const val MAX_BOOK_NAME_LENGTH = 20

fun validateBookName(name: String): Int? = when {
    name.isBlank() -> R.string.book_name_required
    name.trim().length > MAX_BOOK_NAME_LENGTH -> R.string.book_name_too_long
    else -> null
}

/** 保存结果：toast 资源 + 是否成功 */
data class BookEditResult(val success: Boolean, val message: Int)

class BookEditViewModel(
    initial: BookNameModel?,
    private val repo: BookEditRepository = BookEditRepository.Default,
    private val onResult: (BookEditResult) -> Unit = {},
) : ViewModel() {
    val isEditing = initial != null
    private val model = initial ?: BookNameModel()

    var name by mutableStateOf(model.name); private set
    var icon by mutableStateOf(model.icon); private set
    var nameError by mutableStateOf<Int?>(null); private set
    var saving by mutableStateOf(false); private set

    fun updateName(v: String) { name = v; if (nameError != null) nameError = validateBookName(v) }
    fun updateIcon(dataUri: String) { icon = dataUri }

    fun save() {
        nameError = validateBookName(name)
        if (nameError != null || saving) return
        saving = true
        model.name = name.trim(); model.icon = icon
        viewModelScope.launch {
            val r = runCatchingExceptCancel { if (isEditing) repo.update(model) else repo.add(model) }
            saving = false
            onResult(
                if (r.isSuccess) BookEditResult(true, if (isEditing) R.string.book_updated_success else R.string.book_created_success)
                else BookEditResult(false, if (isEditing) R.string.book_update_failed else R.string.book_create_failed)
            )
        }
    }
}
