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

package net.ankio.auto.ui.screen.assetmap

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.db.model.AssetsMapModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

fun amap(id: Long, name: String, map: String = "支付宝", regex: Boolean = false) =
    AssetsMapModel().apply { this.id = id; this.name = name; mapName = map; this.regex = regex }

class FakeAssetMapRepository(vararg m: AssetsMapModel) : AssetMapRepository {
    val data = m.toMutableList()
    var sorts = mutableListOf<List<String>>()
    var reapplied = 0
    override suspend fun list(page: Int, pageSize: Int) = if (page == 1) data.toList() else emptyList()
    override suspend fun put(model: AssetsMapModel) { data.removeAll { it.id == model.id }; data += model }
    override suspend fun remove(id: Long) { data.removeAll { it.id == id } }
    override suspend fun updateSort(names: List<String>) { sorts += names }
    override suspend fun reapply() { reapplied++ }
}

class AssetMapViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun moveSavesOrder() {
        val repo = FakeAssetMapRepository(amap(1, "a"), amap(2, "b"), amap(3, "c"))
        val vm = AssetMapViewModel(repo)
        vm.move(0, 1)
        assertEquals(listOf("b", "a", "c"), repo.sorts.single())
        vm.move(0, -1) // 越界忽略
        assertEquals(1, repo.sorts.size)
    }

    @Test fun deleteAndSave() {
        val repo = FakeAssetMapRepository(amap(1, "a"), amap(2, "b"))
        val vm = AssetMapViewModel(repo)
        vm.requestDelete(vm.list.items[0]); vm.confirmDelete()
        assertEquals(listOf("b"), vm.list.items.map { it.name })
        assertEquals(listOf(2L), repo.data.map { it.id })
        vm.save(amap(5, "new"))
        assertEquals(2, vm.list.items.size)
    }

    @Test fun reapplyNotifies() {
        val repo = FakeAssetMapRepository()
        val msgs = mutableListOf<Int>()
        val vm = AssetMapViewModel(repo, msgs::add)
        vm.requestReapply(); vm.reapply()
        assertFalse(vm.confirmReapply); assertFalse(vm.reapplying)
        assertEquals(1, repo.reapplied)
        assertEquals(listOf(R.string.reapply_success), msgs)
    }
}
