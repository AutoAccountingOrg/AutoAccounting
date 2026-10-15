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

package net.ankio.auto.ui.screen.tagedit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.TagAPI
import org.ezbook.server.db.model.TagModel

interface TagEditRepository {
    suspend fun get(id: Long): TagModel?
    suspend fun groups(): List<String>
    suspend fun nameAvailable(name: String, id: Long): Boolean
    /** 返回 null 表示成功，否则为错误信息 */
    suspend fun save(tag: TagModel): String?

    object Default : TagEditRepository {
        override suspend fun get(id: Long) = TagAPI.getById(id)
        override suspend fun groups() = TagAPI.getGroups()
        override suspend fun nameAvailable(name: String, id: Long) = TagAPI.checkNameAvailable(name, id)
        override suspend fun save(tag: TagModel): String? {
            val r = TagAPI.put(tag)
            return if (r.get("code").asInt == 200) null else r.get("msg").asString
        }
    }
}

sealed interface TagEditEvent {
    data class Saved(val created: Boolean) : TagEditEvent
    data class Error(val text: String) : TagEditEvent
    data object LoadFailed : TagEditEvent
}

const val MAX_TAG_NAME_LENGTH = 50

val PREDEFINED_TAG_GROUPS = listOf("场景", "角色", "属性", "时间", "项目", "情绪", "地点", "平台", "游戏", "其他")

/** 本地校验：返回错误字符串资源，合法返回 null */
fun validateTagName(name: String): Int? = when {
    name.isBlank() -> R.string.tag_name_required
    name.trim().length > MAX_TAG_NAME_LENGTH -> R.string.tag_name_too_long
    else -> null
}

/** 分组候选：预定义在前，已有分组去重追加；按输入过滤（输入恰为某候选时显示全部） */
fun groupSuggestions(existing: List<String>, input: String): List<String> {
    val all = (PREDEFINED_TAG_GROUPS + existing).filter { it.isNotBlank() }.distinct()
    val q = input.trim()
    if (q.isEmpty() || q in all) return all
    return all.filter { it.contains(q, ignoreCase = true) }
}

class TagEditViewModel(
    private val tagId: Long,
    private val repo: TagEditRepository = TagEditRepository.Default,
    private val onEvent: (TagEditEvent) -> Unit = {},
) : ViewModel() {
    val isEditing = tagId > 0
    private var model = TagModel()
    private var checkJob: Job? = null

    var name by mutableStateOf(""); private set
    var group by mutableStateOf(""); private set
    var nameError by mutableStateOf<Int?>(null); private set
    var existingGroups by mutableStateOf<List<String>>(emptyList()); private set
    var saving by mutableStateOf(false); private set
    var loaded by mutableStateOf(!isEditing); private set

    val canSave get() = loaded && !saving && nameError == null && name.isNotBlank()
    val suggestions get() = groupSuggestions(existingGroups, group)

    init {
        viewModelScope.launch {
            if (isEditing) {
                val m = runCatching { repo.get(tagId) }.getOrNull()
                if (m == null) { onEvent(TagEditEvent.LoadFailed); return@launch }
                model = m; name = m.name; group = m.group; loaded = true
            }
            existingGroups = runCatching { repo.groups() }.getOrDefault(emptyList())
        }
    }

    fun updateName(v: String) {
        name = v
        nameError = validateTagName(v)
        checkJob?.cancel()
        if (nameError != null) return
        checkJob = viewModelScope.launch {
            // 网络错误时允许保存，交给服务端判断
            val ok = runCatching { repo.nameAvailable(v.trim(), model.id) }.getOrDefault(true)
            if (!ok && name == v) nameError = R.string.tag_name_exists
        }
    }

    fun updateGroup(v: String) { group = v }

    fun save() {
        if (!canSave) { if (name.isBlank()) nameError = R.string.tag_name_required; return }
        saving = true
        model.name = name.trim(); model.group = group.trim()
        viewModelScope.launch {
            val err = runCatching { repo.save(model) }.getOrElse { it.message ?: "" }
            saving = false
            if (err == null) onEvent(TagEditEvent.Saved(!isEditing)) else onEvent(TagEditEvent.Error(err))
        }
    }
}
