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

package net.ankio.auto.ui.screen.category

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BookNameModel
import org.ezbook.server.db.model.CategoryModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

fun cate(id: Long, name: String, parent: String = "-1", type: BillType = BillType.Expend) =
    CategoryModel().apply { this.id = id; this.name = name; remoteId = "r$id"; remoteParentId = parent; this.type = type }

class FakeCategoryRepository : CategoryRepository {
    val data = mutableListOf(cate(1, "餐饮"), cate(2, "交通"), cate(3, "早餐", "r1"), cate(4, "工资", type = BillType.Income))
    var deleteResult = 1L
    var restored: BookNameModel? = null
    val queries = mutableListOf<Triple<String, BillType, String>>()
    override suspend fun list(bookRemoteId: String, type: BillType, parentRemoteId: String): List<CategoryModel> {
        queries += Triple(bookRemoteId, type, parentRemoteId)
        return data.filter { it.type == type && it.remoteParentId == parentRemoteId }
    }
    override suspend fun delete(id: Long): Long { if (deleteResult > 0) data.removeAll { it.id == id }; return deleteResult }
    override suspend fun restoreDefaults(book: BookNameModel) { restored = book }
}

fun book(remote: String, name: String = remote) = BookNameModel().apply { remoteId = remote; this.name = name }

class CategoryViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun typesExpandAndBook() {
        val repo = FakeCategoryRepository()
        val vm = CategoryViewModel(book("b1"), repo).apply { refresh() }
        assertEquals(listOf("餐饮", "交通"), vm.parents.map { it.name })
        vm.toggle(vm.parents[0])
        assertEquals(listOf("早餐"), vm.children["r1"]?.map { it.name })
        vm.toggle(vm.parents[0])
        assertTrue(vm.children.isEmpty())
        vm.selectType(BillType.Income)
        assertEquals(listOf("工资"), vm.parents.map { it.name })
        vm.switchBook(book("b2"))
        assertEquals("b2", repo.queries.last().first)
    }

    @Test fun editTargets() {
        val vm = CategoryViewModel(book("b"), FakeCategoryRepository())
        val p = cate(1, "餐饮"); val k = cate(3, "早餐", "r1")
        assertEquals(CategoryEditTarget(0, "-1", ""), vm.editTarget(null))
        assertEquals(CategoryEditTarget(0, "r1", "餐饮"), vm.editTarget(null, p))
        assertEquals(CategoryEditTarget(3, "r1", "餐饮"), vm.editTarget(k, p))
        assertEquals(CategoryEditTarget(1, "-1", ""), vm.editTarget(p))
    }

    @Test fun deleteAndRestore() {
        val repo = FakeCategoryRepository()
        val msgs = mutableListOf<CategoryMessage>()
        val vm = CategoryViewModel(book("b1"), repo, msgs::add).apply { refresh() }
        vm.requestDelete(vm.parents[1]); vm.confirmDelete()
        assertEquals(listOf("餐饮"), vm.parents.map { it.name })
        repo.deleteResult = 0
        vm.requestDelete(vm.parents[0]); vm.confirmDelete()
        vm.requestRestore(); vm.restoreDefaults()
        assertEquals("b1", repo.restored?.remoteId)
        assertEquals(listOf<CategoryMessage>(
            CategoryMessage.Info(R.string.delete_category_success),
            CategoryMessage.Error(R.string.delete_failed),
            CategoryMessage.Info(R.string.restore_default_categories_success),
        ), msgs)
    }
}
