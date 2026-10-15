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
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.dataeditor.DataEditor
import net.ankio.auto.ui.screen.dataeditor.DataEditorState
import net.ankio.auto.ui.utils.ToastUtils

/** 数据编辑（上传前替换敏感内容）；API 与旧版一致 */
class DataEditorDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var data: String = ""
    private var callback: ((String) -> Unit)? = null

    fun setData(data: String) = apply { this.data = data }
    fun setOnConfirm(callback: (result: String) -> Unit) = apply { this.callback = callback }

    @Composable
    override fun Content() {
        val state = remember { DataEditorState(data) }
        DataEditor(state, onError = { ToastUtils.error(it) }, onConfirm = { callback?.invoke(it); dismiss() }, onCancel = ::dismiss)
    }
}
