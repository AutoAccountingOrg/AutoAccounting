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
import net.ankio.auto.App
import net.ankio.auto.http.api.AssetsMapAPI
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.dialog.AssetsMapDialog
import net.ankio.auto.ui.screen.assetmap.AssetMapRepository
import net.ankio.auto.ui.screen.assetmap.AssetMapScreen
import net.ankio.auto.ui.screen.assetmap.AssetMapViewModel
import net.ankio.auto.ui.utils.ToastUtils

/** 资产映射 —— nav_graph 宿主；编辑仍复用 AssetsMapDialog */
class AssetMapFragment : ComposeFragment() {
    @Composable
    override fun Content() {
        val vm = viewModel<AssetMapViewModel>(factory = viewModelFactory {
            initializer { AssetMapViewModel(AssetMapRepository.Default) { ToastUtils.info(it) } }
        })
        AssetMapScreen(vm, onBack = ::navigateUp, onEdit = { item ->
            val dialog = BaseSheetDialog.create<AssetsMapDialog>(requireContext())
            item?.let { dialog.setAssetsMapModel(it) }
            dialog.setOnClose(vm::save).show()
        })
    }

    override fun onStop() {
        super.onStop()
        // 离开页面时将映射应用到历史数据（与旧实现一致）
        App.launch { AssetsMapAPI.reapply() }
    }
}
