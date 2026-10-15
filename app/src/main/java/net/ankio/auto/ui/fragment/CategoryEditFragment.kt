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

package net.ankio.auto.ui.fragment

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.ankio.auto.http.api.CategoryAPI
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.categoryedit.CategoryEditArgs
import net.ankio.auto.ui.screen.categoryedit.CategoryEditEvent
import net.ankio.auto.ui.screen.categoryedit.CategoryEditRepository
import net.ankio.auto.ui.screen.categoryedit.CategoryEditScreen
import net.ankio.auto.ui.screen.categoryedit.CategoryEditViewModel
import net.ankio.auto.ui.utils.CategoryUtils
import net.ankio.auto.ui.utils.ToastUtils
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.CategoryModel

/** 分类编辑 —— nav_graph 宿主 */
class CategoryEditFragment : ComposeFragment() {
    @Composable
    override fun Content() {
        val b = arguments
        val args = CategoryEditArgs(
            categoryId = b?.getLong("categoryId", 0L) ?: 0L,
            bookName = b?.getString("bookName", "") ?: "",
            bookRemoteId = b?.getString("bookRemoteId", "") ?: "",
            billType = runCatching { BillType.valueOf(b?.getString("billType", "Expend") ?: "Expend") }.getOrDefault(BillType.Expend),
            parentId = b?.getString("parentId", "-1") ?: "-1",
            parentName = b?.getString("parentCategoryName", "") ?: "",
        )
        val ctx = requireContext().applicationContext
        val repo = object : CategoryEditRepository {
            override suspend fun icons() = withContext(Dispatchers.IO) { CategoryUtils().list(ctx) }
            override suspend fun get(id: Long) = CategoryAPI.getById(id)
            override suspend fun save(model: CategoryModel) = CategoryAPI.save(model)
        }
        val vm = viewModel<CategoryEditViewModel>(factory = viewModelFactory {
            initializer {
                CategoryEditViewModel(args, repo) { e ->
                    when (e) {
                        is CategoryEditEvent.Toast -> if (e.error) ToastUtils.error(getString(e.res)) else ToastUtils.info(getString(e.res))
                        CategoryEditEvent.Close -> navigateUp()
                    }
                }
            }
        })
        CategoryEditScreen(vm, onBack = ::navigateUp)
    }
}
