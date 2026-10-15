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

import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.gson.Gson
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.bookedit.BookEditRepository
import net.ankio.auto.ui.screen.bookedit.BookEditScreen
import net.ankio.auto.ui.screen.bookedit.BookEditViewModel
import net.ankio.auto.ui.screen.bookedit.BookIconEncoder
import net.ankio.auto.ui.utils.ToastUtils
import org.ezbook.server.db.model.BookNameModel

/** 账本编辑 —— nav_graph 宿主；参数 bookModel 为 BookNameModel 的 JSON，缺省为新建 */
class BookEditFragment : ComposeFragment() {
    private var vm: BookEditViewModel? = null

    private val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        uri ?: return@registerForActivityResult
        viewLifecycleOwner.lifecycleScope.launch {
            val data = runCatching { BookIconEncoder.encode(requireContext(), uri) }
                .onFailure { Logger.e("Failed to process selected image", it) }
            when {
                data.isFailure -> ToastUtils.error(getString(R.string.image_process_failed))
                data.getOrNull() == null -> ToastUtils.error(getString(R.string.image_load_failed))
                else -> { vm?.updateIcon(data.getOrThrow()!!); ToastUtils.info(getString(R.string.icon_selected)) }
            }
        }
    }

    @Composable
    override fun Content() {
        val initial = arguments?.getString("bookModel")?.let { runCatching { Gson().fromJson(it, BookNameModel::class.java) }.getOrNull() }
        val viewModel = viewModel<BookEditViewModel>(factory = viewModelFactory {
            initializer {
                BookEditViewModel(initial, BookEditRepository.Default) { r ->
                    if (r.success) { ToastUtils.info(getString(r.message)); navigateUp() } else ToastUtils.error(getString(r.message))
                }
            }
        }).also { vm = it }
        BookEditScreen(viewModel, onBack = ::navigateUp, onPickIcon = {
            runCatching { picker.launch("image/*") }.onFailure {
                Logger.e("Failed to open image picker", it)
                ToastUtils.error(getString(R.string.icon_select_failed))
            }
        })
    }
}
