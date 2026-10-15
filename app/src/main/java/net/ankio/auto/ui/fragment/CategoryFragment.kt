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

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import com.google.gson.Gson
import net.ankio.auto.R
import net.ankio.auto.http.api.CategoryAPI
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.dialog.BookSelectorDialog
import net.ankio.auto.ui.screen.category.CategoryMessage
import net.ankio.auto.ui.screen.category.CategoryRepository
import net.ankio.auto.ui.screen.category.CategoryScreen
import net.ankio.auto.ui.screen.category.CategoryViewModel
import net.ankio.auto.ui.utils.CategoryUtils
import net.ankio.auto.ui.utils.ToastUtils
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BookNameModel
import org.ezbook.server.db.model.CategoryModel
import org.ezbook.server.tools.MD5HashTable

/** 分类管理 —— nav_graph 宿主；参数 [ARG_BOOK_MODEL] 为账本 JSON */
class CategoryFragment : ComposeFragment() {
    companion object {
        const val ARG_BOOK_MODEL = "arg_book_model"
    }

    private var vm: CategoryViewModel? = null

    private object Repo : CategoryRepository {
        override suspend fun list(bookRemoteId: String, type: BillType, parentRemoteId: String) = CategoryAPI.list(bookRemoteId, type, parentRemoteId)
        override suspend fun delete(id: Long) = CategoryAPI.delete(id)
        override suspend fun restoreDefaults(book: BookNameModel) {
            val defaults: List<CategoryModel> = CategoryUtils().setDefaultCategory(book)
            CategoryAPI.put(defaults, MD5HashTable.md5(Gson().toJson(defaults)))
        }
    }

    override fun onResume() {
        super.onResume()
        vm?.refresh()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        vm?.let { outState.putString(ARG_BOOK_MODEL, Gson().toJson(it.book)) }
    }

    @Composable
    override fun Content() {
        val book = arguments?.getString(ARG_BOOK_MODEL)?.let { runCatching { Gson().fromJson(it, BookNameModel::class.java) }.getOrNull() }
        if (book == null) { navigateUp(); return }
        val viewModel = viewModel<CategoryViewModel>(factory = viewModelFactory {
            initializer {
                CategoryViewModel(book, Repo) { m ->
                    when (m) {
                        is CategoryMessage.Info -> ToastUtils.info(getString(m.res))
                        is CategoryMessage.Error -> ToastUtils.error(getString(m.res))
                    }
                }
            }
        }).also { if (vm == null) { vm = it; it.refresh() } }
        CategoryScreen(
            viewModel, onBack = ::navigateUp,
            onSwitchBook = {
                BaseSheetDialog.create<BookSelectorDialog>(requireContext()).setShowSelect(false)
                    .setCallback { b, _ -> viewModel.switchBook(b) }.show()
            },
            onEdit = { t ->
                findNavController().navigate(R.id.categoryEditFragment, Bundle().apply {
                    putLong("categoryId", t.categoryId)
                    putString("bookName", viewModel.book.name)
                    putString("bookRemoteId", viewModel.book.remoteId)
                    putString("billType", viewModel.type.name)
                    putString("parentId", t.parentId)
                    putString("parentCategoryName", t.parentName)
                })
            },
        )
    }
}
