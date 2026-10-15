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

package net.ankio.auto.ui.screen.tag

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.TagAPI
import net.ankio.auto.ui.utils.TagUtils
import org.ezbook.server.db.model.TagModel

interface TagRepository {
    suspend fun all(): List<TagModel>
    suspend fun remove(id: Long)
    suspend fun defaults(): List<TagModel>
    /** 返回 null 表示成功，否则为错误信息 */
    suspend fun batchInsert(tags: List<TagModel>): String?

    object Default : TagRepository {
        override suspend fun all() = TagAPI.all()
        override suspend fun remove(id: Long) { TagAPI.remove(id) }
        override suspend fun defaults() = TagUtils.setDefaultTags()
        override suspend fun batchInsert(tags: List<TagModel>): String? {
            val r = TagAPI.batchInsert(tags)
            return if (r.get("code").asInt == 200) null else r.get("msg").asString
        }
    }
}

/** 消息：资源 id 或原文 */
sealed interface TagMessage {
    data class Res(val id: Int) : TagMessage
    data class Text(val text: String) : TagMessage
}

/** 按分组聚合，空组名归入 [otherName]，保持首次出现顺序（与旧实现一致） */
fun groupTags(tags: List<TagModel>, otherName: String = "其他"): List<Pair<String, List<TagModel>>> =
    tags.groupBy { it.group.ifEmpty { otherName } }.toList()

class TagViewModel(
    private val repo: TagRepository = TagRepository.Default,
    private val notify: (TagMessage) -> Unit = {},
) : ViewModel() {

    var groups by mutableStateOf<List<Pair<String, List<TagModel>>>>(emptyList()); private set
    var loaded by mutableStateOf(false); private set
    var pendingDelete by mutableStateOf<TagModel?>(null); private set
    var confirmRestore by mutableStateOf(false); private set

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            groups = runCatching { groupTags(repo.all()) }.getOrDefault(emptyList())
            loaded = true
        }
    }

    fun requestDelete(t: TagModel) { pendingDelete = t }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDelete() {
        val t = pendingDelete ?: return
        pendingDelete = null
        viewModelScope.launch {
            repo.remove(t.id)
            notify(TagMessage.Res(R.string.tag_deleted_successfully))
            refresh()
        }
    }

    fun requestRestore() { confirmRestore = true }
    fun cancelRestore() { confirmRestore = false }
    fun restoreDefaults() {
        confirmRestore = false
        viewModelScope.launch {
            val tags = repo.defaults()
            if (tags.isEmpty()) { notify(TagMessage.Res(R.string.restore_default_tags_failed)); return@launch }
            val err = repo.batchInsert(tags)
            if (err == null) { notify(TagMessage.Res(R.string.restore_default_tags_success)); refresh() }
            else notify(TagMessage.Text(err))
        }
    }
}
