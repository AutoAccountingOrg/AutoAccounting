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
import net.ankio.auto.http.api.AssetsAPI
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.assetedit.AssetEditEvent
import net.ankio.auto.ui.screen.assetedit.AssetEditRepository
import net.ankio.auto.ui.screen.assetedit.AssetEditScreen
import net.ankio.auto.ui.screen.assetedit.AssetEditViewModel
import net.ankio.auto.ui.screen.assetedit.assetTypes
import net.ankio.auto.ui.utils.AssetsUtils
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.db.model.AssetsModel

/** 资产编辑 —— nav_graph 宿主 */
class AssetEditFragment : ComposeFragment() {
    @Composable
    override fun Content() {
        val id = arguments?.getLong("assetId", 0L) ?: 0L
        val ctx = requireContext().applicationContext
        val repo = object : AssetEditRepository {
            override suspend fun icons() = AssetsUtils.list(ctx)
            override suspend fun get(id: Long) = AssetsAPI.getById(id)
            override suspend fun save(model: AssetsModel) = AssetsAPI.save(model)
        }
        val vm = viewModel<AssetEditViewModel>(factory = viewModelFactory {
            initializer {
                AssetEditViewModel(id, repo, assetTypes(PrefManager.featureDebt)) { e ->
                    when (e) {
                        is AssetEditEvent.Toast -> if (e.error) ToastUtils.error(getString(e.res)) else ToastUtils.info(getString(e.res))
                        AssetEditEvent.Close -> navigateUp()
                    }
                }
            }
        })
        AssetEditScreen(vm, onBack = ::navigateUp)
    }
}
