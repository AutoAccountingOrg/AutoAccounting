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

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.ui.models.OrderGroup
import net.ankio.auto.ui.screen.common.BillRowPrefs
import net.ankio.auto.ui.screen.common.billRowData
import org.ezbook.server.constant.BillState
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

fun bill(id: Long, type: BillType = BillType.Expend, money: Double = 10.0) = BillInfoModel().apply {
    this.id = id; this.type = type; this.money = money; cateName = "餐饮"; accountNameFrom = "微信"; accountNameTo = "银行卡"
}

class FakeBillRepository(var data: List<OrderGroup> = emptyList()) : BillRepository {
    val calls = mutableListOf<Triple<List<String>, Pair<Int?, Int?>, String>>()
    val removed = mutableListOf<Long>()
    var cleared = false
    override suspend fun grouped(states: List<String>, year: Int?, month: Int?, keyword: String): List<OrderGroup> {
        calls += Triple(states, year to month, keyword); return data
    }
    override suspend fun remove(id: Long) { removed += id }
    override suspend fun clear() { cleared = true; data = emptyList() }
}

class BillViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private val now = Calendar.getInstance().apply { set(2026, Calendar.MARCH, 5) }

    @Test fun helpers() {
        assertEquals(listOf("Synced", "Edited", "Wait2Edit"), billStates(null))
        assertEquals(listOf("Synced"), billStates(BillState.Synced))
        assertEquals("2026-03", monthLabel(2026, 3))
        val g = listOf(OrderGroup("d1", listOf(bill(1))), OrderGroup("d2", listOf(bill(2), bill(3))))
        assertEquals(listOf("d2"), removeBill(g, 1).map { it.date })
    }

    @Test fun filtersDriveQueries() {
        val repo = FakeBillRepository()
        val vm = BillViewModel(repo, now = now, searchDebounceMs = 0)
        vm.reload()
        vm.selectState(BillState.Wait2Edit)
        vm.selectAllTime()
        vm.openSearch(); vm.search("咖啡")
        vm.selectMonth(2025, 12)
        assertEquals(listOf(
            Triple(billStates(null), 2026 to 3, ""),
            Triple(listOf("Wait2Edit"), 2026 to 3, ""),
            Triple(listOf("Wait2Edit"), null to null, ""),
            Triple(listOf("Wait2Edit"), null to null, "咖啡"),
            Triple(listOf("Wait2Edit"), 2025 to 12, "咖啡"),
        ), repo.calls)
        vm.closeSearch()
        assertFalse(vm.searching); assertEquals("", repo.calls.last().third)
    }

    @Test fun deleteWithAndWithoutConfirm() {
        val repo = FakeBillRepository(listOf(OrderGroup("d", listOf(bill(1), bill(2)))))
        var confirm = true
        val vm = BillViewModel(repo, { confirm }, now)
        vm.reload()
        vm.requestDelete(vm.groups[0].bills[0])
        assertTrue(vm.pendingDelete != null); assertTrue(repo.removed.isEmpty())
        vm.confirmDeletePending()
        confirm = false
        vm.requestDelete(vm.groups[0].bills[0])
        assertNull(vm.pendingDelete)
        assertEquals(listOf(1L, 2L), repo.removed)
        assertTrue(vm.groups.isEmpty())
        vm.requestClear(); vm.clearAll()
        assertTrue(repo.cleared)
    }

    @Test fun rowData() {
        val prefs = BillRowPrefs(assetManage = true, baseCurrency = "CNY", flagNotCount = true, flagNotBudget = false, showMore = true, multiCurrency = false, expenseRed = true)
        val str: (Int, Array<out Any>) -> String = { id, a -> "$id:${a.joinToString()}" }
        val e = billRowData(bill(1), prefs, "默认账本", "12:00:00", str)
        assertEquals("餐饮", e.category); assertEquals("餐饮", e.categoryIconName)
        assertEquals("- ", e.sign); assertNull(e.toAccount); assertEquals("微信", e.fromAccount)
        val t = billRowData(bill(2, BillType.Transfer).apply { bookName = "默认账本"; flag = BillInfoModel.FLAG_NOT_COUNT }, prefs, "默认账本", "", str)
        assertEquals("${R.string.float_transfer}:", t.category)
        assertEquals("银行卡", t.toAccount); assertEquals("", t.sign); assertNull(t.book); assertTrue(t.flagNotCount)
        val r = billRowData(bill(3, BillType.IncomeRefund), prefs.copy(assetManage = false), "x", "", str)
        assertEquals("+ ", r.sign); assertNull(r.fromAccount); assertNull(r.categoryIconName)
    }
}
