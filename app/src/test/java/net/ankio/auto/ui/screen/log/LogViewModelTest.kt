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

import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.constant.LogLevel
import org.ezbook.server.db.model.LogModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FakeLogRepository(vararg l: LogModel) : LogRepository {
    val data = l.toMutableList()
    val queries = mutableListOf<Pair<String, List<String>>>()
    override suspend fun list(page: Int, size: Int, app: String, levels: List<String>): List<LogModel> {
        queries += app to levels
        return data.filter { (app.isEmpty() || it.app == app) && (levels.isEmpty() || it.level.name in levels) }
            .drop((page - 1) * size).take(size)
    }
    override suspend fun apps() = data.map { it.app }.distinct()
    override suspend fun clear() { data.clear() }
}

class LogViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val repo = FakeLogRepository(
        LogModel(1, LogLevel.INFO, "a.app", message = "hello"),
        LogModel(2, LogLevel.ERROR, "b.app", message = "boom"),
    )

    @Test fun filtersPassThrough() {
        val vm = LogViewModel(repo)
        vm.filterLevel(LogLevel.ERROR)
        assertEquals(listOf(2), vm.list.items.map { it.id })
        vm.filterApp("a.app"); vm.filterLevel(null)
        assertEquals(listOf(1), vm.list.items.map { it.id })
        assertEquals("a.app" to emptyList<String>(), repo.queries.last())
        vm.loadApps()
        assertEquals(listOf("a.app", "b.app"), vm.apps)
    }

    @Test fun clearEmpties() {
        val vm = LogViewModel(repo)
        vm.requestClear(); vm.clear()
        assertTrue(vm.list.items.isEmpty())
    }

    @Test fun truncatesByCodePoint() {
        assertEquals("ab...", truncateLog("abc", 2))
        assertEquals("😀...", truncateLog("😀😀", 1))
        assertEquals("abc", truncateLog("abc", 3))
    }
}
