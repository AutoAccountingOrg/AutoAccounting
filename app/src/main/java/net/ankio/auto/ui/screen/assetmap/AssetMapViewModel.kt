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

package net.ankio.auto.ui.screen.assetmap

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.AssetsMapAPI
import net.ankio.auto.ui.screen.common.PagedList
import org.ezbook.server.db.model.AssetsMapModel

interface AssetMapRepository {
    suspend fun list(page: Int, pageSize: Int): List<AssetsMapModel>
    suspend fun put(model: AssetsMapModel)
    suspend fun remove(id: Long)
    suspend fun updateSort(names: List<String>)
    suspend fun reapply()

    object Default : AssetMapRepository {
        override suspend fun list(page: Int, pageSize: Int) = AssetsMapAPI.list(page, pageSize)
        override suspend fun put(model: AssetsMapModel) { AssetsMapAPI.put(model) }
        override suspend fun remove(id: Long) { AssetsMapAPI.remove(id) }
        override suspend fun updateSort(names: List<String>) {
            AssetsMapAPI.updateSort(names.mapIndexed { i, n -> AssetsMapAPI.SortItem(n, i) })
        }
        override suspend fun reapply() { AssetsMapAPI.reapply() }
    }
}

class AssetMapViewModel(
    private val repo: AssetMapRepository = AssetMapRepository.Default,
    private val notify: (Int) -> Unit = {},
) : ViewModel() {
    val list = PagedList(viewModelScope) { page, size -> repo.list(page, size) }

    var pendingDelete by mutableStateOf<AssetsMapModel?>(null); private set
    var confirmReapply by mutableStateOf(false); private set
    var reapplying by mutableStateOf(false); private set

    init { list.reload() }

    fun save(model: AssetsMapModel) {
        viewModelScope.launch { repo.put(model); list.reload() }
    }

    /** 上下移动一位并立即保存当前已加载项的顺序 */
    fun move(index: Int, delta: Int) {
        val to = index + delta
        if (to !in list.items.indices) return
        list.move(index, to)
        val names = list.items.map { it.name }
        viewModelScope.launch { repo.updateSort(names) }
    }

    fun requestDelete(m: AssetsMapModel) { pendingDelete = m }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDelete() {
        val m = pendingDelete ?: return
        pendingDelete = null
        list.removeWhere { it.id == m.id }
        viewModelScope.launch { repo.remove(m.id) }
    }

    fun requestReapply() { confirmReapply = true }
    fun cancelReapply() { confirmReapply = false }
    fun reapply() {
        confirmReapply = false
        reapplying = true
        viewModelScope.launch {
            runCatching { repo.reapply() }
            reapplying = false
            notify(R.string.reapply_success)
        }
    }
}
