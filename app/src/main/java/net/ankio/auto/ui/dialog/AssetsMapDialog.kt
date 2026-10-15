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
import androidx.compose.runtime.remember
import net.ankio.auto.R
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.assetmapedit.AssetMapEditor
import net.ankio.auto.ui.screen.assetmapedit.AssetMapEditorState
import net.ankio.auto.ui.utils.ToastUtils
import org.ezbook.server.db.model.AssetsMapModel

/** 资产映射编辑弹窗（Compose 内容）；API 与旧版一致 */
class AssetsMapDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var model: AssetsMapModel = AssetsMapModel()
    private var onClose: ((AssetsMapModel) -> Unit)? = null

    fun setAssetsMapModel(model: AssetsMapModel) = apply { this.model = model }
    fun setOnClose(callback: (AssetsMapModel) -> Unit) = apply { onClose = callback }

    @Composable
    override fun Content() {
        val state = remember(model) { AssetMapEditorState(model) }
        AssetMapEditor(state,
            onPickTarget = { BaseSheetDialog.create<AssetsSelectorDialog>(ctx).setCallback { state.target = it.name }.show() },
            onCancel = { dismiss() },
            onSave = {
                val m = state.commit()
                if (m == null) ToastUtils.error(ctx.getString(R.string.map_empty))
                else { onClose?.invoke(m); dismiss() }
            })
    }
}
