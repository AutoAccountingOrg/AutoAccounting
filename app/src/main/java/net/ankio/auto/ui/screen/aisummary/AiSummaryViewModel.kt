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

package net.ankio.auto.ui.screen.aisummary

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.AnalysisTaskAPI
import net.ankio.auto.ui.screen.common.PagedList
import org.ezbook.server.db.model.AnalysisTaskModel

interface AnalysisTaskRepository {
    suspend fun page(page: Int, size: Int): List<AnalysisTaskModel>
    suspend fun create(title: String, start: Long, end: Long): Long?
    suspend fun delete(id: Long): Boolean
    suspend fun clearAll(): Boolean

    object Default : AnalysisTaskRepository {
        override suspend fun page(page: Int, size: Int) = AnalysisTaskAPI.getTasksPage(page, size)
        override suspend fun create(title: String, start: Long, end: Long) = AnalysisTaskAPI.createTask(title, start, end)
        override suspend fun delete(id: Long) = AnalysisTaskAPI.deleteTask(id)
        override suspend fun clearAll() = AnalysisTaskAPI.clearAllTasks()
    }
}

sealed interface AiSummaryMessage {
    data class Info(val res: Int) : AiSummaryMessage
    data class Error(val res: Int) : AiSummaryMessage
}

/** 自动刷新节奏：前 5 次（每 15s）都刷新，之后每 4 次（约 1 分钟）刷新一次 */
fun shouldAutoRefresh(tick: Int) = tick <= 5 || tick % 4 == 0

class AiSummaryViewModel(
    private val repo: AnalysisTaskRepository = AnalysisTaskRepository.Default,
    private val notify: (AiSummaryMessage) -> Unit = {},
    autoRefreshMs: Long = 15_000,
) : ViewModel() {

    val list = PagedList(viewModelScope) { p, s -> repo.page(p, s) }
    var pendingDelete by mutableStateOf<AnalysisTaskModel?>(null); private set
    var confirmClear by mutableStateOf(false); private set

    init {
        list.reload()
        if (autoRefreshMs > 0) viewModelScope.launch {
            var tick = 0
            while (true) {
                delay(autoRefreshMs)
                if (shouldAutoRefresh(++tick)) list.reload()
            }
        }
    }

    fun create(title: String, start: Long, end: Long) {
        viewModelScope.launch {
            if (repo.create(title, start, end) != null) {
                notify(AiSummaryMessage.Info(R.string.analysis_task_created))
                list.reload()
            } else notify(AiSummaryMessage.Error(R.string.analysis_task_create_failed))
        }
    }

    fun requestDelete(t: AnalysisTaskModel) { pendingDelete = t }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDelete() {
        val t = pendingDelete ?: return
        pendingDelete = null
        viewModelScope.launch { repo.delete(t.id); list.reload() }
    }

    fun requestClear() { confirmClear = true }
    fun cancelClear() { confirmClear = false }
    fun confirmClearAll() {
        confirmClear = false
        viewModelScope.launch {
            if (repo.clearAll()) { notify(AiSummaryMessage.Info(R.string.clear_all_analysis_success)); list.reload() }
            else notify(AiSummaryMessage.Error(R.string.clear_all_analysis_failed))
        }
    }
}
