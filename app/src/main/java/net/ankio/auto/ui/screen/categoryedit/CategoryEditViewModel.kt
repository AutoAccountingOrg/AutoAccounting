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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.CategoryAPI
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.CategoryModel

interface CategoryEditRepository {
    /** 可选图标库（name + icon） */
    suspend fun icons(): List<CategoryModel>
    suspend fun get(id: Long): CategoryModel?
    /** 返回保存后的 id，<=0 表示失败 */
    suspend fun save(model: CategoryModel): Long
}

/** 页面参数（来自 nav Bundle） */
data class CategoryEditArgs(
    val categoryId: Long = 0,
    val bookName: String = "",
    val bookRemoteId: String = "",
    val billType: BillType = BillType.Expend,
    val parentId: String = "-1",
    val parentName: String = "",
)

sealed interface CategoryEditEvent {
    data class Toast(val res: Int, val error: Boolean) : CategoryEditEvent
    data object Close : CategoryEditEvent
}

fun filterIcons(icons: List<CategoryModel>, query: String): List<CategoryModel> =
    if (query.isBlank()) icons else icons.filter { it.name?.contains(query.trim(), ignoreCase = true) == true }

class CategoryEditViewModel(
    val args: CategoryEditArgs,
    private val repo: CategoryEditRepository,
    private val onEvent: (CategoryEditEvent) -> Unit = {},
) : ViewModel() {
    val isEditing = args.categoryId > 0
    private var model = CategoryModel()

    var name by mutableStateOf(""); private set
    var query by mutableStateOf(""); private set
    var icons by mutableStateOf<List<CategoryModel>>(emptyList()); private set
    var selected by mutableStateOf<CategoryModel?>(null); private set
    var loaded by mutableStateOf(false); private set

    val visibleIcons get() = filterIcons(icons, query)

    init {
        viewModelScope.launch {
            icons = runCatching { repo.icons() }.getOrDefault(emptyList())
            if (isEditing) {
                val m = runCatching { repo.get(args.categoryId) }
                when {
                    m.isFailure -> { fail(R.string.category_load_failed); return@launch }
                    m.getOrNull() == null -> { fail(R.string.category_not_found); return@launch }
                }
                model = m.getOrThrow()!!
                name = model.name.orEmpty()
                selected = icons.find { it.icon == model.icon } ?: CategoryModel().apply { icon = model.icon }
            } else {
                icons.firstOrNull()?.let(::selectIcon)
            }
            loaded = true
        }
    }

    private fun fail(res: Int) { onEvent(CategoryEditEvent.Toast(res, true)); onEvent(CategoryEditEvent.Close) }

    fun updateName(v: String) { name = v }
    fun updateQuery(v: String) { query = v }

    /** 选择图标；名称为空或仍是上一个图标名时，用图标名填充 */
    fun selectIcon(icon: CategoryModel) {
        val prev = selected?.name
        if (name.isBlank() || name == prev) name = icon.name.orEmpty()
        selected = icon
    }

    fun save() {
        val n = name.trim()
        if (n.isEmpty()) { onEvent(CategoryEditEvent.Toast(R.string.category_name_empty, true)); return }
        val icon = selected ?: run { onEvent(CategoryEditEvent.Toast(R.string.category_icon_empty, true)); return }
        model.apply {
            this.name = n
            remoteBookId = args.bookRemoteId
            type = args.billType
            remoteParentId = args.parentId
            this.icon = icon.icon
        }
        viewModelScope.launch {
            val id = runCatching { repo.save(model) }.getOrDefault(0L)
            if (id > 0) {
                onEvent(CategoryEditEvent.Toast(R.string.save_category_success, false)); onEvent(CategoryEditEvent.Close)
            } else onEvent(CategoryEditEvent.Toast(R.string.save_failed, true))
        }
    }
}
