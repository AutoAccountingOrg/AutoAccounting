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
import net.ankio.auto.ui.screen.asset.AssetRepository
import net.ankio.auto.ui.screen.asset.AssetScreen
import net.ankio.auto.ui.screen.asset.AssetViewModel
import net.ankio.auto.ui.utils.ToastUtils

/** 资产管理 —— nav_graph 宿主 */
class AssetFragment : ComposeFragment() {
    private var vm: AssetViewModel? = null

    override fun onResume() {
        super.onResume()
        vm?.reload()
    }

    @Composable
    override fun Content() {
        val viewModel = viewModel<AssetViewModel>(factory = viewModelFactory {
            initializer { AssetViewModel(AssetRepository.Default) { ToastUtils.info(getString(it)) } }
        }).also { if (vm == null) { vm = it; it.reload() } }
        AssetScreen(viewModel, onBack = ::navigateUp, showCurrency = net.ankio.auto.utils.PrefManager.featureMultiCurrency, onEdit = { id ->
            findNavController().navigate(R.id.assetEditFragment, Bundle().apply { putLong("assetId", id) })
        })
    }
}
