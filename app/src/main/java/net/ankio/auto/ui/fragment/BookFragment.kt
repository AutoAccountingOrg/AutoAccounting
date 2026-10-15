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
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.book.BookRepository
import net.ankio.auto.ui.screen.book.BookScreen
import net.ankio.auto.ui.screen.book.BookViewModel
import net.ankio.auto.ui.utils.ToastUtils

/** 账本管理 —— nav_graph 宿主 */
class BookFragment : ComposeFragment() {
    private var vm: BookViewModel? = null

    override fun onResume() {
        super.onResume()
        vm?.refresh()
    }

    @Composable
    override fun Content() {
        val viewModel = viewModel<BookViewModel>(factory = viewModelFactory {
            initializer { BookViewModel(BookRepository.Default) { ToastUtils.info(it) } }
        }).also { vm = it }
        BookScreen(viewModel, onBack = ::navigateUp, onEdit = { book ->
            val bundle = Bundle().apply { book?.let { putString("bookModel", Gson().toJson(it)) } }
            findNavController().navigate(R.id.bookEditFragment, bundle)
        })
    }
}
