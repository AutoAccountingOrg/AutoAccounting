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
import android.view.View
import android.view.ViewGroup
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.sheet.SheetBuilderContent
import net.ankio.auto.ui.screen.sheet.SheetButton

/** 按钮回调：dialog + which（0=确认，1=取消） */
typealias SheetListener = (dialog: BottomSheetDialogBuilder, which: Int) -> Unit

/**
 * 通用确认弹窗（Compose 内容）；链式 API 与旧版一致。
 * 子类可重写 [Body] 在消息与按钮之间放置自定义内容。
 */
open class BottomSheetDialogBuilder internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var title by mutableStateOf<String?>(null)
    private val messages = mutableStateListOf<String>()
    private val customViews = mutableStateListOf<View>()
    protected var positive by mutableStateOf<SheetButton?>(null)
    private var negative by mutableStateOf<SheetButton?>(null)

    override fun setTitle(titleId: Int) { setTitleInt(titleId) }
    open fun setTitle(title: String): BottomSheetDialogBuilder = apply { this.title = title }
    open fun setTitleInt(title: Int): BottomSheetDialogBuilder = setTitle(ctx.getString(title))
    open fun setMessage(message: String): BottomSheetDialogBuilder = apply { messages += message }
    open fun setMessage(messageId: Int): BottomSheetDialogBuilder = setMessage(ctx.getString(messageId))

    open fun setPositiveButton(text: String, listener: SheetListener?): BottomSheetDialogBuilder =
        apply { positive = SheetButton(text) { listener?.invoke(this, 0); dismiss() } }
    open fun setPositiveButton(textId: Int, listener: SheetListener?): BottomSheetDialogBuilder =
        setPositiveButton(ctx.getString(textId), listener)
    open fun setNegativeButton(text: String, listener: SheetListener?): BottomSheetDialogBuilder =
        apply { negative = SheetButton(text) { listener?.invoke(this, 1); dismiss() } }
    open fun setNegativeButton(textId: Int, listener: SheetListener?): BottomSheetDialogBuilder =
        setNegativeButton(ctx.getString(textId), listener)

    /** 兼容旧调用：以 AndroidView 嵌入任意 View */
    open fun addCustomView(view: View): BottomSheetDialogBuilder = apply { customViews += view }

    @Composable
    protected open fun Body() {
        customViews.forEach { v ->
            AndroidView(factory = { (v.parent as? ViewGroup)?.removeView(v); v }, modifier = Modifier.fillMaxWidth())
        }
    }

    @Composable
    override fun Content() {
        SheetBuilderContent(title, messages, positive, negative) { Body() }
    }
}
