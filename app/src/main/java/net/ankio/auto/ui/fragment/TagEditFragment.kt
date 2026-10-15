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
import net.ankio.auto.R
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.tagedit.TagEditEvent
import net.ankio.auto.ui.screen.tagedit.TagEditRepository
import net.ankio.auto.ui.screen.tagedit.TagEditScreen
import net.ankio.auto.ui.screen.tagedit.TagEditViewModel
import net.ankio.auto.ui.utils.ToastUtils

/** 标签编辑 —— nav_graph 宿主 */
class TagEditFragment : ComposeFragment() {
    @Composable
    override fun Content() {
        val tagId = arguments?.getLong("tagId", 0) ?: 0
        val vm = viewModel<TagEditViewModel>(factory = viewModelFactory {
            initializer {
                TagEditViewModel(tagId, TagEditRepository.Default) { e ->
                    when (e) {
                        is TagEditEvent.Saved -> {
                            ToastUtils.info(if (e.created) R.string.tag_created_successfully else R.string.tag_updated_successfully)
                            navigateUp()
                        }
                        is TagEditEvent.Error -> ToastUtils.error(e.text)
                        TagEditEvent.LoadFailed -> { ToastUtils.error(R.string.load_tag_failed); navigateUp() }
                    }
                }
            }
        })
        TagEditScreen(vm, onBack = ::navigateUp)
    }
}
