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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.http.api.CategoryMapAPI
import net.ankio.auto.ui.screen.common.PagedList
import org.ezbook.server.db.model.CategoryMapModel

interface CategoryMapRepository {
    suspend fun list(page: Int, pageSize: Int, search: String): List<CategoryMapModel>
    suspend fun put(model: CategoryMapModel)

    object Default : CategoryMapRepository {
        override suspend fun list(page: Int, pageSize: Int, search: String) = CategoryMapAPI.list(page, pageSize, search)
        override suspend fun put(model: CategoryMapModel) { CategoryMapAPI.put(model) }
    }
}

class CategoryMapViewModel(
    private val repo: CategoryMapRepository = CategoryMapRepository.Default,
) : ViewModel() {

    var search by mutableStateOf("")
        private set

    val list = PagedList(viewModelScope) { page, size -> repo.list(page, size, search) }

    init { list.reload() }

    fun onSearch(text: String) {
        if (text == search) return
        search = text
        list.reload()
    }

    /** 选择目标分类后保存映射 */
    fun updateMapping(item: CategoryMapModel, mapName: String) {
        val updated = CategoryMapModel().apply { id = item.id; name = item.name; this.mapName = mapName }
        list.replace({ it.id == item.id }, updated)
        viewModelScope.launch { repo.put(updated) }
    }
}
