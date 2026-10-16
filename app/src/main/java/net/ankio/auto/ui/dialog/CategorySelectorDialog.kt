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
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import net.ankio.auto.R
import net.ankio.auto.http.api.CategoryAPI
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.categoryselect.CategorySelector
import net.ankio.auto.ui.screen.categoryselect.CategorySelectorState
import net.ankio.auto.ui.utils.ToastUtils
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.CategoryModel

/** 分类选择弹窗（Compose 内容）；API 与旧版一致 */
class CategorySelectorDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var book: String = ""
    private var type: BillType = BillType.Expend
    private var callback: ((CategoryModel?, CategoryModel?) -> Unit)? = null

    fun setBook(bookID: String) = apply { book = bookID }
    private var bookName: String? = null
    /** 传账本名，在弹窗内异步解析 id：先弹出面板再加载，避免点击后数秒无反馈 */
    fun setBookName(name: String) = apply { bookName = name }
    fun setType(type: BillType) = apply { this.type = type }
    fun setCallback(callback: (CategoryModel?, CategoryModel?) -> Unit) = apply { this.callback = callback }
    private var typeCallback: ((BillType) -> Unit)? = null
    /** 用户切换到另一收支类型并确认时回调新类型 */
    fun setOnTypeChanged(cb: (BillType) -> Unit) = apply { typeCallback = cb }

    @Composable
    override fun Content() {
        var cur by remember { mutableStateOf(type) }
        var bookId by remember { mutableStateOf(book) }
        var resolved by remember { mutableStateOf(bookName == null) }
        val state = remember(bookId, resolved, cur) { CategorySelectorState { CategoryAPI.list(bookId, cur, it) } }
        LaunchedEffect(Unit) {
            val n = bookName
            if (n != null) { bookId = net.ankio.auto.http.api.BookNameAPI.getBook(n).remoteId; resolved = true }
        }
        LaunchedEffect(state) { if (resolved) state.refresh() }
        CategorySelector(state, title = stringResource(R.string.title_category), type = cur, onTypeChange = { cur = it }) { p, c ->
            if (p == null) { ToastUtils.error(R.string.useless_category); return@CategorySelector }
            net.ankio.auto.ui.screen.categoryselect.changedType(type, cur)?.let { typeCallback?.invoke(it) }
            callback?.invoke(p, c); dismiss()
        }
    }
}
