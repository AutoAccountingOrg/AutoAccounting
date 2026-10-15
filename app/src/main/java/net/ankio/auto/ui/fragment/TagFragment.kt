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
import net.ankio.auto.R
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.tag.TagMessage
import net.ankio.auto.ui.screen.tag.TagRepository
import net.ankio.auto.ui.screen.tag.TagScreen
import net.ankio.auto.ui.screen.tag.TagViewModel
import net.ankio.auto.ui.utils.ToastUtils

/** 标签管理 —— nav_graph 宿主 */
class TagFragment : ComposeFragment() {
    private var vm: TagViewModel? = null

    override fun onResume() {
        super.onResume()
        vm?.refresh()
    }

    @Composable
    override fun Content() {
        val viewModel = viewModel<TagViewModel>(factory = viewModelFactory {
            initializer {
                TagViewModel(TagRepository.Default) { m ->
                    when (m) {
                        is TagMessage.Res -> if (m.id == R.string.restore_default_tags_failed) ToastUtils.error(m.id) else ToastUtils.info(m.id)
                        is TagMessage.Text -> ToastUtils.error(m.text)
                    }
                }
            }
        }).also { vm = it }
        TagScreen(viewModel, onBack = ::navigateUp, onEdit = { id ->
            findNavController().navigate(R.id.tagEditFragment, Bundle().apply { putLong("tagId", id) })
        })
    }
}
