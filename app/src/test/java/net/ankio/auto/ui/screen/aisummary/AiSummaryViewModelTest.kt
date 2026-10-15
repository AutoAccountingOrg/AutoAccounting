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

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.constant.AnalysisTaskStatus
import org.ezbook.server.db.model.AnalysisTaskModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

fun task(id: Long, status: AnalysisTaskStatus = AnalysisTaskStatus.COMPLETED) =
    AnalysisTaskModel().apply { this.id = id; title = "t$id"; this.status = status }

class FakeAnalysisRepo(vararg t: AnalysisTaskModel) : AnalysisTaskRepository {
    val data = t.toMutableList()
    var createOk = true
    var clearOk = true
    override suspend fun page(page: Int, size: Int) = data.drop((page - 1) * size).take(size)
    override suspend fun create(title: String, start: Long, end: Long): Long? =
        if (createOk) (data.size + 1L).also { data += task(it, AnalysisTaskStatus.PENDING) } else null
    override suspend fun delete(id: Long) = data.removeAll { it.id == id }
    override suspend fun clearAll() = clearOk.also { if (it) data.clear() }
}

class AiSummaryViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun refreshCadence() {
        assertEquals(listOf(1, 2, 3, 4, 5, 8, 12, 16), (1..16).filter(::shouldAutoRefresh))
    }

    @Test fun createSuccessAndFailure() {
        val repo = FakeAnalysisRepo()
        val msgs = mutableListOf<AiSummaryMessage>()
        val vm = AiSummaryViewModel(repo, msgs::add, autoRefreshMs = 0)
        vm.create("本月", 0, 1)
        assertEquals(1, vm.list.items.size)
        assertEquals(AiSummaryMessage.Info(R.string.analysis_task_created), msgs.last())
        repo.createOk = false
        vm.create("本月", 0, 1)
        assertEquals(AiSummaryMessage.Error(R.string.analysis_task_create_failed), msgs.last())
    }

    @Test fun deleteAndClear() {
        val repo = FakeAnalysisRepo(task(1), task(2))
        val msgs = mutableListOf<AiSummaryMessage>()
        val vm = AiSummaryViewModel(repo, msgs::add, autoRefreshMs = 0)
        vm.requestDelete(vm.list.items[0]); vm.confirmDelete()
        assertEquals(listOf(2L), vm.list.items.map { it.id })
        repo.clearOk = false
        vm.requestClear(); vm.confirmClearAll()
        assertFalse(vm.confirmClear)
        assertEquals(AiSummaryMessage.Error(R.string.clear_all_analysis_failed), msgs.last())
        repo.clearOk = true
        vm.confirmClearAll()
        assertTrue(vm.list.items.isEmpty())
    }
}
