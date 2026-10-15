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
import net.ankio.auto.R
import net.ankio.auto.http.api.BillAPI
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.billmore.BillMoreList
import net.ankio.auto.ui.screen.billmore.BillMoreState
import net.ankio.auto.ui.screen.common.BillRowPrefs
import org.ezbook.server.db.model.BillInfoModel

/** 合并账单详情弹窗（Compose 内容）：点击编辑子账单，长按取消合并；API 与旧版一致 */
class BillMoreDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var billInfoModel: BillInfoModel? = null
    private var onReload: ((BillMoreDialog) -> Unit)? = null

    fun setBillInfo(billInfo: BillInfoModel) = apply { billInfoModel = billInfo }
    fun setOnReload(callback: (BillMoreDialog) -> Unit) = apply { onReload = callback }

    @Composable
    override fun Content() {
        val id = billInfoModel?.id ?: return
        val state = remember { BillMoreState { BillAPI.getBillByGroup(id) } }
        val prefs = remember { BillRowPrefs() }
        LaunchedEffect(state) { state.refresh() }
        BillMoreList(state, prefs,
            onEdit = { b -> BaseSheetDialog.create<BillEditorDialog>(ctx).setBillInfo(b).setOnConfirm { state.replace(it) }.show() },
            onUngroup = { b ->
                BaseSheetDialog.create<BottomSheetDialogBuilder>(ctx)
                    .setTitleInt(R.string.un_group_title).setMessage(R.string.un_group_message)
                    .setPositiveButton(R.string.sure_msg) { _, _ -> launch { BillAPI.unGroup(b.id); onReload?.invoke(this@BillMoreDialog) } }
                    .setNegativeButton(R.string.cancel_msg) { _, _ -> }.show()
            })
    }
}
