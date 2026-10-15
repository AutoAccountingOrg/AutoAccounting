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
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.update.UpdateSheet
import net.ankio.auto.update.UpdateModel

/** 应用/规则更新弹窗（Compose 内容）；API 与旧版一致 */
class UpdateDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var updateModel: UpdateModel? = null
    private var onClickUpdate: (() -> Unit)? = null
    private var ruleTitle: String = ""

    fun setUpdateModel(model: UpdateModel) = apply { updateModel = model }
    fun setOnClickUpdate(callback: () -> Unit) = apply { onClickUpdate = callback }
    fun setRuleTitle(title: String) = apply { ruleTitle = title }

    @Composable
    override fun Content() {
        val m = updateModel ?: return
        UpdateSheet(ruleTitle, m.version, m.date, m.log) { onClickUpdate?.invoke(); dismiss() }
    }

    override fun onDialogDestroy() {
        onClickUpdate = null
        super.onDialogDestroy()
    }
}
