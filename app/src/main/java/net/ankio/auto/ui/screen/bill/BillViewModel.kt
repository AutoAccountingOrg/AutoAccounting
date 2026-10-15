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

package net.ankio.auto.ui.screen.bill

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.ankio.auto.http.api.BillAPI
import net.ankio.auto.ui.models.OrderGroup
import org.ezbook.server.constant.BillState
import org.ezbook.server.db.model.BillInfoModel
import java.util.Calendar

interface BillRepository {
    /** year/month 为空表示全部时间 */
    suspend fun grouped(states: List<String>, year: Int?, month: Int?, keyword: String): List<OrderGroup>
    suspend fun remove(id: Long)
    suspend fun clear()

    object Default : BillRepository {
        override suspend fun grouped(states: List<String>, year: Int?, month: Int?, keyword: String) =
            BillAPI.listGrouped(states.toMutableList(), year, month, keyword)
        override suspend fun remove(id: Long) { BillAPI.remove(id) }
        override suspend fun clear() { BillAPI.clear() }
    }
}

/** null = 全部状态 */
fun billStates(state: BillState?): List<String> =
    state?.let { listOf(it.name) } ?: listOf(BillState.Synced.name, BillState.Edited.name, BillState.Wait2Edit.name)

fun monthLabel(year: Int, month: Int) = "%d-%02d".format(year, month)

/** 本地删除一条账单，空分组一并移除 */
fun removeBill(groups: List<OrderGroup>, id: Long): List<OrderGroup> =
    groups.map { it.copy(bills = it.bills.filterNot { b -> b.id == id }) }.filter { it.bills.isNotEmpty() }

fun replaceBill(groups: List<OrderGroup>, bill: BillInfoModel): List<OrderGroup> =
    groups.map { g -> g.copy(bills = g.bills.map { if (it.id == bill.id) bill else it }) }

class BillViewModel(
    private val repo: BillRepository = BillRepository.Default,
    private val confirmDelete: () -> Boolean = { true },
    now: Calendar = Calendar.getInstance(),
    private val searchDebounceMs: Long = 300,
) : ViewModel() {
    var groups by mutableStateOf<List<OrderGroup>>(emptyList()); private set
    var loaded by mutableStateOf(false); private set
    /** null 表示全部时间 */
    var month by mutableStateOf<Pair<Int, Int>?>(now.get(Calendar.YEAR) to now.get(Calendar.MONTH) + 1); private set
    var state by mutableStateOf<BillState?>(null); private set
    var keyword by mutableStateOf(""); private set
    var searching by mutableStateOf(false); private set
    var pendingDelete by mutableStateOf<BillInfoModel?>(null); private set
    var confirmClear by mutableStateOf(false); private set

    private var loadJob: Job? = null

    fun reload(debounce: Boolean = false) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (debounce) delay(searchDebounceMs)
            val m = month
            groups = runCatching { repo.grouped(billStates(state), m?.first, m?.second, keyword) }.getOrDefault(emptyList())
            loaded = true
        }
    }

    fun selectMonth(year: Int, month: Int) { this.month = year to month; reload() }
    fun selectAllTime() { month = null; reload() }
    fun selectState(s: BillState?) { state = s; reload() }

    fun openSearch() { searching = true }
    fun closeSearch() { searching = false; keyword = ""; reload() }
    fun search(text: String) { keyword = text; reload(debounce = true) }

    fun updated(bill: BillInfoModel) { groups = replaceBill(groups, bill) }

    fun requestDelete(bill: BillInfoModel) { if (confirmDelete()) pendingDelete = bill else delete(bill) }
    fun cancelDelete() { pendingDelete = null }
    fun confirmDeletePending() { pendingDelete?.let(::delete); pendingDelete = null }
    private fun delete(bill: BillInfoModel) {
        groups = removeBill(groups, bill.id)
        viewModelScope.launch { repo.remove(bill.id) }
    }

    fun requestClear() { confirmClear = true }
    fun cancelClear() { confirmClear = false }
    fun clearAll() {
        confirmClear = false
        viewModelScope.launch { repo.clear(); reload() }
    }
}
