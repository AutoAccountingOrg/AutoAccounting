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

package net.ankio.auto.ui.screen.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.ankio.auto.ui.screen.common.PagedList
import org.ezbook.server.constant.DataType
import org.ezbook.server.db.model.AppDataModel

interface DataRepository {
    suspend fun list(app: String, type: String, match: Boolean?, page: Int, limit: Int, search: String): List<AppDataModel>
    /** 有数据的应用：包名 -> 应用名（未安装的应用会被过滤） */
    suspend fun apps(): Map<String, String>
    suspend fun delete(id: Long)
    suspend fun clear()
}

private val RULE_NAME_REGEX = "\\[(.*?)]".toRegex()

/** 规则名形如 "[支付宝]收款"，取方括号内部分 */
fun extractRuleName(rule: String): String = RULE_NAME_REGEX.find(rule)?.groupValues?.get(1) ?: rule

/** 适配请求 issue（无匹配规则或为 AI 生成规则时） */
fun ruleHelpIssue(item: AppDataModel, appVersion: String, ruleVersion: String, url: String, timeout: String): Pair<String, String> {
    val title = "[Adaptation Request][${item.type.name}]${item.app}"
    val body = """
<!------ 
 1. 请不要手动复制数据，下面的链接中已包含数据；
 2. 您可以新增信息，但是不要删除本页任何内容；
 3. 一般情况下，您直接划到底部点击submit即可。
 ------>
## 自动记账版本
$appVersion
## 本地规则版本
${ruleVersion.ifEmpty { "未知" }}
## 数据链接
[数据过期时间：$timeout]($url)
## 其他信息
<!------ 
 1. 您可以在下面添加说明信息。
 ------>
""".trimIndent()
    return title to body
}

/** 规则错误反馈 issue */
fun ruleBugIssue(item: AppDataModel, appVersion: String, url: String, timeout: String, desc: String): Pair<String, String> {
    val title = "[Bug Report][${item.type.name}]${item.app}"
    val ver = if (item.version.isNotEmpty()) " (规则版本: ${item.version})" else ""
    val body = """
<!------ 
 1. 请不要手动复制数据，下面的链接中已包含数据；
 2. 该功能是反馈规则识别错误的，请勿写其他无关内容；
 ------>
## 自动记账版本
$appVersion
## 规则
${item.rule}$ver
## 数据
[数据过期时间：$timeout]($url)
## 说明
$desc
""".trimIndent()
    return title to body
}

class DataViewModel(
    private val repo: DataRepository,
    private val searchDebounceMs: Long = 300,
) : ViewModel() {
    var app by mutableStateOf(""); private set
    var type by mutableStateOf<DataType?>(null); private set
    var match by mutableStateOf<Boolean?>(null); private set
    var search by mutableStateOf(""); private set
    var searching by mutableStateOf(false); private set
    var apps by mutableStateOf<Map<String, String>>(emptyMap()); private set
    var pendingDelete by mutableStateOf<AppDataModel?>(null); private set
    var confirmClear by mutableStateOf(false); private set

    val list = PagedList(viewModelScope) { page, size -> repo.list(app, type?.name.orEmpty(), match, page, size, search) }
    private var searchJob: Job? = null

    init { list.reload() }

    fun loadApps() { viewModelScope.launch { apps = runCatching { repo.apps() }.getOrDefault(emptyMap()) } }

    fun filterApp(pkg: String) { app = pkg; list.reload() }
    fun filterType(t: DataType?) { type = t; list.reload() }
    fun filterMatch(m: Boolean?) { match = m; list.reload() }

    fun openSearch() { searching = true }
    fun closeSearch() { searching = false; if (search.isNotEmpty()) { search = ""; list.reload() } }
    fun onSearch(text: String) {
        search = text
        searchJob?.cancel()
        searchJob = viewModelScope.launch { delay(searchDebounceMs); list.reload() }
    }

    fun requestDelete(item: AppDataModel) { pendingDelete = item }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDelete() {
        val item = pendingDelete ?: return
        pendingDelete = null
        list.removeWhere { it.id == item.id }
        viewModelScope.launch { repo.delete(item.id) }
    }

    fun requestClear() { confirmClear = true }
    fun cancelClear() { confirmClear = false }
    fun clearAll() {
        confirmClear = false
        viewModelScope.launch { repo.clear(); list.reload() }
    }
}
