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

package net.ankio.auto.ui.screen.assetedit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import org.ezbook.server.constant.AssetsType
import org.ezbook.server.constant.Currency
import org.ezbook.server.db.model.AssetsModel

interface AssetEditRepository {
    suspend fun icons(): List<AssetsModel>
    suspend fun get(id: Long): AssetsModel?
    /** 返回保存后的 id，<=0 表示失败 */
    suspend fun save(model: AssetsModel): Long
}

sealed interface AssetEditEvent {
    data class Toast(val res: Int, val error: Boolean) : AssetEditEvent
    data object Close : AssetEditEvent
}

/** 债务功能关闭时只提供普通/信用 */
fun assetTypes(debt: Boolean) =
    if (debt) AssetsType.entries.toList() else listOf(AssetsType.NORMAL, AssetsType.CREDIT)

fun filterAssetIcons(icons: List<AssetsModel>, q: String) =
    if (q.isBlank()) icons else icons.filter { it.name.contains(q.trim(), ignoreCase = true) }

class AssetEditViewModel(
    private val assetId: Long,
    private val repo: AssetEditRepository,
    val types: List<AssetsType>,
    private val onEvent: (AssetEditEvent) -> Unit = {},
) : ViewModel() {
    val isEditing = assetId > 0
    private var model = AssetsModel().apply { type = AssetsType.NORMAL; currency = Currency.CNY }

    var name by mutableStateOf(""); private set
    var type by mutableStateOf(AssetsType.NORMAL); private set
    var currency by mutableStateOf(Currency.CNY); private set
    var query by mutableStateOf(""); private set
    var icons by mutableStateOf<List<AssetsModel>>(emptyList()); private set
    var selected by mutableStateOf<AssetsModel?>(null); private set
    var loaded by mutableStateOf(false); private set

    val visibleIcons get() = filterAssetIcons(icons, query)

    init {
        viewModelScope.launch {
            icons = runCatching { repo.icons() }.getOrDefault(emptyList())
            if (isEditing) {
                val r = runCatching { repo.get(assetId) }
                val m = r.getOrNull()
                if (m == null) {
                    onEvent(AssetEditEvent.Toast(if (r.isFailure) R.string.asset_load_failed else R.string.asset_not_found, true))
                    onEvent(AssetEditEvent.Close); return@launch
                }
                model = m; name = m.name; type = m.type; currency = m.currency
                selected = icons.find { it.icon == m.icon } ?: AssetsModel().apply { icon = m.icon }
            } else icons.firstOrNull()?.let(::selectIcon)
            loaded = true
        }
    }

    fun updateName(v: String) { name = v }
    fun updateQuery(v: String) { query = v }
    fun updateType(t: AssetsType) { type = t }
    fun updateCurrency(c: Currency) { currency = c }

    /** 新建时名称为空或仍是上个图标名，则以图标名为建议 */
    fun selectIcon(icon: AssetsModel) {
        if (!isEditing && (name.isBlank() || name == selected?.name)) name = icon.name
        selected = icon
    }

    fun save() {
        val n = name.trim()
        if (n.isEmpty()) { onEvent(AssetEditEvent.Toast(R.string.asset_name_empty, true)); return }
        val icon = selected ?: run { onEvent(AssetEditEvent.Toast(R.string.asset_icon_empty, true)); return }
        model.apply { this.name = n; this.icon = icon.icon; this.type = this@AssetEditViewModel.type; this.currency = this@AssetEditViewModel.currency }
        viewModelScope.launch {
            val id = runCatching { repo.save(model) }.getOrDefault(0L)
            if (id > 0) { onEvent(AssetEditEvent.Toast(R.string.save_asset_success, false)); onEvent(AssetEditEvent.Close) }
            else onEvent(AssetEditEvent.Toast(R.string.save_failed, true))
        }
    }
}
