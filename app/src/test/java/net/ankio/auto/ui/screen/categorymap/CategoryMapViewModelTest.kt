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

package net.ankio.auto.ui.screen.categorymap

import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.db.model.CategoryMapModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FakeCategoryMapRepository(n: Int) : CategoryMapRepository {
    val data = (1..n).map { i -> CategoryMapModel().apply { id = i.toLong(); name = "raw$i"; mapName = "" } }.toMutableList()
    val puts = mutableListOf<CategoryMapModel>()
    override suspend fun list(page: Int, pageSize: Int, search: String) =
        data.filter { it.name.contains(search) }.drop((page - 1) * pageSize).take(pageSize)
    override suspend fun put(model: CategoryMapModel) { puts += model }
}

class CategoryMapViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun loadsFirstPageAndMore() {
        val vm = CategoryMapViewModel(FakeCategoryMapRepository(45))
        assertEquals(30, vm.list.items.size)
        vm.list.loadMore()
        assertEquals(45, vm.list.items.size)
        assertTrue(vm.list.endReached)
    }

    @Test fun searchReloads() {
        val vm = CategoryMapViewModel(FakeCategoryMapRepository(45))
        vm.onSearch("raw4")
        assertEquals(listOf(4L, 40, 41, 42, 43, 44, 45), vm.list.items.map { it.id })
    }

    @Test fun updateMappingPersistsAndReplaces() {
        val repo = FakeCategoryMapRepository(2)
        val vm = CategoryMapViewModel(repo)
        vm.updateMapping(vm.list.items[0], "餐饮-早餐")
        assertEquals("餐饮-早餐", repo.puts.single().mapName)
        assertEquals("餐饮-早餐", vm.list.items[0].mapName)
    }
}
