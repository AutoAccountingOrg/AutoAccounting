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

package net.ankio.auto.ui.dialog

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import net.ankio.auto.http.api.AssetsAPI
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.assetselect.AssetSelectorList
import net.ankio.auto.ui.screen.assetselect.AssetSelectorState
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.constant.AssetsType
import org.ezbook.server.db.model.AssetsModel

/** 资产选择弹窗（Compose 内容）；API 与旧版一致 */
class AssetsSelectorDialog private constructor(context: Context) : ComposeSheetDialog(context) {
    private var filter: List<AssetsType> = emptyList()
    private var callback: ((AssetsModel) -> Unit)? = null

    fun setFilter(filter: List<AssetsType>) = apply { this.filter = filter }
    fun setCallback(callback: (AssetsModel) -> Unit) = apply { this.callback = callback }

    private var current: String? = null
    fun setCurrent(name: String) = apply { current = name }

    @Composable
    override fun Content() {
        val state = remember { AssetSelectorState { AssetsAPI.list() } }
        LaunchedEffect(filter) { state.refresh(filter) }
        AssetSelectorList(state, PrefManager.featureMultiCurrency, title = androidx.compose.ui.res.stringResource(net.ankio.auto.R.string.asset_picker_title), current = current) { callback?.invoke(it); dismiss() }
    }
}
