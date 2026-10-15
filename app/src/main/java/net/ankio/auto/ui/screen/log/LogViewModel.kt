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

package net.ankio.auto.ui.screen.log

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.http.api.LogAPI
import net.ankio.auto.ui.screen.common.PagedList
import org.ezbook.server.constant.LogLevel
import org.ezbook.server.db.model.LogModel

interface LogRepository {
    suspend fun list(page: Int, size: Int, app: String, levels: List<String>): List<LogModel>
    suspend fun apps(): List<String>
    suspend fun clear()

    object Default : LogRepository {
        override suspend fun list(page: Int, size: Int, app: String, levels: List<String>) = LogAPI.list(page, size, app, levels)
        override suspend fun apps() = LogAPI.getApps()
        override suspend fun clear() { LogAPI.clear() }
    }
}

/** 超过 [max] 个码点时截断并追加省略号（按码点，避免截断 emoji） */
fun truncateLog(message: String, max: Int = 1024): String =
    if (message.codePointCount(0, message.length) > max) message.substring(0, message.offsetByCodePoints(0, max)) + "..."
    else message

class LogViewModel(private val repo: LogRepository = LogRepository.Default) : ViewModel() {

    /** 空串表示全部应用 */
    var appFilter by mutableStateOf(""); private set
    /** null 表示全部级别 */
    var levelFilter by mutableStateOf<LogLevel?>(null); private set
    var apps by mutableStateOf<List<String>>(emptyList()); private set
    var confirmClear by mutableStateOf(false); private set

    val list = PagedList(viewModelScope) { p, s -> repo.list(p, s, appFilter, listOfNotNull(levelFilter?.name)) }

    init { list.reload() }

    fun loadApps() { viewModelScope.launch { apps = runCatching { repo.apps() }.getOrDefault(emptyList()) } }

    fun filterApp(app: String) { appFilter = app; list.reload() }
    fun filterLevel(level: LogLevel?) { levelFilter = level; list.reload() }

    fun requestClear() { confirmClear = true }
    fun cancelClear() { confirmClear = false }
    fun clear() {
        confirmClear = false
        viewModelScope.launch { repo.clear(); list.reload() }
    }
}
