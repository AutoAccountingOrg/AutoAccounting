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
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.whitelist.AppWhiteListScreen
import net.ankio.auto.ui.screen.whitelist.AppWhiteListViewModel
import net.ankio.auto.ui.screen.whitelist.WhiteListRepository

/** 监听应用白名单 —— nav_graph 宿主 */
class AppWhiteListFragment : ComposeFragment() {
    @Composable
    override fun Content() {
        val app = requireContext().applicationContext
        val vm = viewModel<AppWhiteListViewModel>(factory = viewModelFactory {
            initializer { AppWhiteListViewModel(WhiteListRepository.Default(app)) }
        })
        AppWhiteListScreen(vm, onBack = ::navigateUp)
    }
}
