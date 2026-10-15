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

package net.ankio.auto.ui.screen.categoryedit

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.CategoryModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

fun icon(name: String) = CategoryModel().apply { this.name = name; icon = "u/$name" }

class FakeCategoryEditRepository(var existing: CategoryModel? = null) : CategoryEditRepository {
    var iconList = listOf(icon("餐饮"), icon("交通"), icon("购物"))
    val saved = mutableListOf<CategoryModel>()
    var saveId = 7L
    override suspend fun icons() = iconList
    override suspend fun get(id: Long) = existing
    override suspend fun save(model: CategoryModel): Long { saved += model; return saveId }
}

class CategoryEditViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun filter() {
        val all = listOf(icon("早餐"), icon("交通"))
        assertEquals(listOf("早餐"), filterIcons(all, " 早 ").map { it.name })
        assertEquals(all, filterIcons(all, ""))
    }

    @Test fun createUsesIconNameUntilEdited() {
        val repo = FakeCategoryEditRepository()
        val events = mutableListOf<CategoryEditEvent>()
        val vm = CategoryEditViewModel(CategoryEditArgs(bookRemoteId = "b1", billType = BillType.Income, parentId = "p"), repo, events::add)
        assertEquals("餐饮", vm.name)
        vm.selectIcon(repo.iconList[1])
        assertEquals("交通", vm.name)
        vm.updateName("通勤")
        vm.selectIcon(repo.iconList[2])
        assertEquals("通勤", vm.name)
        vm.save()
        val m = repo.saved.single()
        assertEquals(listOf("通勤", "u/购物", "b1", "p"), listOf(m.name, m.icon, m.remoteBookId, m.remoteParentId))
        assertEquals(BillType.Income, m.type)
        assertEquals(listOf(CategoryEditEvent.Toast(R.string.save_category_success, false), CategoryEditEvent.Close), events)
    }

    @Test fun editKeepsNameAndHandlesMissing() {
        val repo = FakeCategoryEditRepository(CategoryModel().apply { id = 3; name = "午饭"; icon = "u/餐饮" })
        val vm = CategoryEditViewModel(CategoryEditArgs(categoryId = 3), repo)
        assertEquals("午饭", vm.name)
        assertEquals("餐饮", vm.selected?.name)
        val events = mutableListOf<CategoryEditEvent>()
        CategoryEditViewModel(CategoryEditArgs(categoryId = 9), FakeCategoryEditRepository(null), events::add)
        assertEquals(listOf(CategoryEditEvent.Toast(R.string.category_not_found, true), CategoryEditEvent.Close), events)
    }

    @Test fun saveValidation() {
        val repo = FakeCategoryEditRepository().apply { iconList = emptyList(); saveId = 0 }
        val events = mutableListOf<CategoryEditEvent>()
        val vm = CategoryEditViewModel(CategoryEditArgs(), repo, events::add)
        vm.save(); vm.updateName("x"); vm.save()
        vm.selectIcon(icon("y")); vm.save()
        assertEquals(listOf(R.string.category_name_empty, R.string.category_icon_empty, R.string.save_failed),
            events.map { (it as CategoryEditEvent.Toast).res })
    }
}
