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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import net.ankio.auto.http.api.BookNameAPI
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.bookselect.BookSelectorList
import net.ankio.auto.ui.screen.bookselect.BookSelectorState
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BookNameModel

/** 账本选择弹窗（Compose 内容）；API 与旧版一致 */
class BookSelectorDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var showSelect by mutableStateOf(false)
    private var reloadKey by mutableStateOf(0)
    private var callback: ((BookNameModel, BillType) -> Unit)? = null

    private var title by mutableStateOf<String?>(null)
    fun setTitle(title: String) = apply { this.title = title }
    fun setShowSelect(show: Boolean) = apply { showSelect = show }
    private var current: String? = null
    fun setCurrent(name: String) = apply { current = name }
    fun setCallback(callback: (BookNameModel, BillType) -> Unit) = apply { this.callback = callback }
    fun refreshData() { reloadKey++ }

    @Composable
    override fun Content() {
        val state = remember { BookSelectorState({ BookNameAPI.list() }, { PrefManager.defaultBook }) }
        LaunchedEffect(reloadKey) { state.refresh() }
        BookSelectorList(state, showSelect, title, current) { b, type -> callback?.invoke(b, type); dismiss() }
    }

    override fun onDialogDestroy() {
        super.onDialogDestroy()
        callback = null
    }
}
