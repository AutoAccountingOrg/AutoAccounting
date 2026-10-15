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
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.dialog.BookSelectorDialog
import net.ankio.auto.ui.dialog.CategorySelectorDialog
import net.ankio.auto.ui.screen.categorymap.CategoryMapScreen
import net.ankio.auto.ui.screen.categorymap.CategoryMapViewModel
import net.ankio.auto.utils.BillTool

/** 分类映射 —— nav_graph 宿主；选择器暂沿用旧 View 弹窗 */
class CategoryMapFragment : ComposeFragment() {
    @Composable
    override fun Content() {
        val vm = viewModel<CategoryMapViewModel>()
        CategoryMapScreen(vm, onBack = ::navigateUp, onEdit = { item ->
            BaseSheetDialog.create<BookSelectorDialog>(requireActivity())
                .setShowSelect(true)
                .setCallback { book, type ->
                    BaseSheetDialog.create<CategorySelectorDialog>(requireActivity())
                        .setBook(book.remoteId)
                        .setType(type)
                        .setCallback { c1, c2 ->
                            vm.updateMapping(item, BillTool.getCateName(c1?.name ?: "", c2?.name))
                        }
                        .show()
                }
                .show()
        })
    }
}
