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

package net.ankio.auto.ui.screen.asset

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.AssetsAPI
import org.ezbook.server.constant.AssetsType
import org.ezbook.server.db.model.AssetsModel

interface AssetRepository {
    suspend fun list(): List<AssetsModel>
    suspend fun save(asset: AssetsModel)
    suspend fun delete(id: Long)

    object Default : AssetRepository {
        override suspend fun list() = AssetsAPI.list()
        override suspend fun save(asset: AssetsModel) { AssetsAPI.save(asset) }
        override suspend fun delete(id: Long) { AssetsAPI.delete(id) }
    }
}

fun assetTypeName(t: AssetsType) = when (t) {
    AssetsType.NORMAL -> R.string.type_normal
    AssetsType.CREDIT -> R.string.type_credit
    AssetsType.BORROWER -> R.string.type_borrower
    AssetsType.CREDITOR -> R.string.type_creditor
}

/** 按类型筛选（null = 全部），类型分组、组内按 sort */
fun arrangeAssets(all: List<AssetsModel>, type: AssetsType?) =
    all.filter { type == null || it.type == type }.sortedWith(compareBy<AssetsModel> { it.type.ordinal }.thenBy { it.sort })

/** 只允许同类型相邻项交换 */
fun canMove(list: List<AssetsModel>, from: Int, to: Int) =
    from in list.indices && to in list.indices && list[from].type == list[to].type

class AssetViewModel(
    private val repo: AssetRepository = AssetRepository.Default,
    private val notify: (Int) -> Unit = {},
) : ViewModel() {
    var type by mutableStateOf<AssetsType?>(null); private set
    var items by mutableStateOf<List<AssetsModel>>(emptyList()); private set
    var loaded by mutableStateOf(false); private set
    var pendingDelete by mutableStateOf<AssetsModel?>(null); private set

    fun reload() {
        viewModelScope.launch {
            items = arrangeAssets(runCatching { repo.list() }.getOrDefault(emptyList()), type)
            loaded = true
        }
    }

    fun filter(t: AssetsType?) { type = t; reload() }

    /** 移动后按当前顺序重写同类型资产的 sort 并保存 */
    fun move(index: Int, delta: Int) {
        val to = index + delta
        if (!canMove(items, index, to)) return
        val list = items.toMutableList().apply { add(to, removeAt(index)) }
        val sameType = list.filter { it.type == list[to].type }
        sameType.forEachIndexed { i, a -> a.sort = i }
        items = list
        viewModelScope.launch { runCatching { sameType.forEach { repo.save(it) } }.onFailure { reload() } }
    }

    fun requestDelete(a: AssetsModel) { pendingDelete = a }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDelete() {
        val a = pendingDelete ?: return
        pendingDelete = null
        viewModelScope.launch {
            repo.delete(a.id)
            notify(R.string.delete_asset_success)
            reload()
        }
    }
}
