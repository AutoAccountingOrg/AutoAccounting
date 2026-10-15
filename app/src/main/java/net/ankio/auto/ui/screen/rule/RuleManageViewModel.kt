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

package net.ankio.auto.ui.screen.rule

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.PagedList
import org.ezbook.server.db.model.CategoryRuleModel
import org.ezbook.server.db.model.RuleModel

interface RuleRepository {
    suspend fun rules(app: String, type: String, creator: String, page: Int, limit: Int, search: String): List<RuleModel>
    /** 有规则的应用：包名 -> 名称（未安装的过滤掉），保持顺序 */
    suspend fun apps(): List<Pair<String, String>>
    suspend fun update(rule: RuleModel)
    suspend fun delete(id: Int)
    suspend fun categoryRules(page: Int, limit: Int): List<CategoryRuleModel>
    suspend fun putCategoryRule(rule: CategoryRuleModel)
    suspend fun removeCategoryRule(id: Long)
}

/** 系统规则描述（仅针对几个常见来源给出提示） */
fun ruleDescriptionRes(rule: RuleModel): Int? = when {
    rule.app.contains("com.tencent.mm") -> R.string.rule_desc_wechat_notice
    rule.app.contains("com.eg.android.AlipayGphone") -> R.string.rule_desc_alipay_app
    rule.app.contains("com.android.phone") -> R.string.rule_desc_sms_hint
    rule.type.lowercase() == "notice" -> R.string.rule_desc_other_notice
    else -> null
}

class DataRulesViewModel(private val repo: RuleRepository, private val toast: (Int) -> Unit = {}, private val debounceMs: Long = 300) : ViewModel() {
    var apps by mutableStateOf<List<Pair<String, String>>>(emptyList()); private set
    var app by mutableStateOf(""); private set
    var type by mutableStateOf(""); private set
    var creator by mutableStateOf(""); private set
    var search by mutableStateOf(""); private set
    var searching by mutableStateOf(false); private set
    var pendingDelete by mutableStateOf<RuleModel?>(null); private set
    /** 用于在原对象被就地修改后触发重组 */
    var version by mutableStateOf(0); private set
    val list = PagedList(viewModelScope) { p, s -> repo.rules(app, type, creator, p, s, search) }
    private var searchJob: Job? = null

    /** 加载应用列表；当前未选或已不存在时选中第一个（与旧版侧栏一致） */
    fun refresh() {
        viewModelScope.launch {
            apps = runCatching { repo.apps() }.getOrDefault(emptyList())
            if (apps.none { it.first == app }) app = apps.firstOrNull()?.first.orEmpty()
            list.reload()
        }
    }

    fun selectApp(pkg: String) { app = pkg; list.reload() }
    fun filterType(t: String) { type = t; list.reload() }
    fun filterCreator(c: String) { creator = c; list.reload() }
    fun openSearch() { searching = true }
    fun closeSearch() { searching = false; if (search.isNotEmpty()) { search = ""; list.reload() } }
    fun onSearch(t: String) {
        search = t; searchJob?.cancel()
        searchJob = viewModelScope.launch { delay(debounceMs); list.reload() }
    }

    fun setEnabled(rule: RuleModel, on: Boolean) {
        rule.enabled = on; version++
        viewModelScope.launch { repo.update(rule); toast(if (on) R.string.rule_enabled_successfully else R.string.rule_disabled_successfully) }
    }

    fun setAutoRecord(rule: RuleModel, on: Boolean) {
        rule.autoRecord = on; version++
        viewModelScope.launch { repo.update(rule); toast(if (on) R.string.auto_record_enabled_successfully else R.string.auto_record_disabled_successfully) }
    }

    fun requestDelete(rule: RuleModel) { pendingDelete = rule }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDelete() {
        val r = pendingDelete ?: return
        pendingDelete = null
        list.removeWhere { it.id == r.id }
        viewModelScope.launch { repo.delete(r.id); toast(R.string.rule_deleted_successfully) }
    }
}

class CategoryRulesViewModel(private val repo: RuleRepository) : ViewModel() {
    val list = PagedList(viewModelScope) { p, s -> repo.categoryRules(p, s) }
    var selecting by mutableStateOf(false); private set
    var selected by mutableStateOf<Set<Long>>(emptySet()); private set
    var pendingDelete by mutableStateOf<CategoryRuleModel?>(null); private set
    var confirmBatch by mutableStateOf(false); private set

    fun reload() = list.reload()

    /** 上下移动并持久化所有排序（替代拖拽） */
    fun move(from: Int, to: Int) {
        if (to !in list.items.indices) return
        list.move(from, to)
        val snapshot = list.items
        viewModelScope.launch { snapshot.forEachIndexed { i, r -> r.sort = i; repo.putCategoryRule(r) } }
    }

    fun enterSelection() { selecting = true; selected = emptySet() }
    fun exitSelection() { selecting = false; selected = emptySet(); confirmBatch = false }
    fun toggle(id: Long) { selected = if (id in selected) selected - id else selected + id }
    val allSelected get() = list.items.isNotEmpty() && selected.size == list.items.size
    fun toggleAll() { selected = if (allSelected) emptySet() else list.items.map { it.id }.toSet() }

    fun requestBatchDelete() { if (selected.isNotEmpty()) confirmBatch = true }
    fun cancelBatchDelete() { confirmBatch = false }
    fun batchDelete() {
        val ids = selected
        list.removeWhere { it.id in ids }
        exitSelection()
        viewModelScope.launch { ids.forEach { repo.removeCategoryRule(it) } }
    }

    fun requestDelete(r: CategoryRuleModel) { pendingDelete = r }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDelete() {
        val r = pendingDelete ?: return
        pendingDelete = null
        list.removeWhere { it.id == r.id }
        viewModelScope.launch { repo.removeCategoryRule(r.id) }
    }
}
