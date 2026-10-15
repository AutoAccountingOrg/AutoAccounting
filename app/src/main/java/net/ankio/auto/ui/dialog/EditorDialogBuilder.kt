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
import android.text.InputType
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import net.ankio.auto.ui.screen.sheet.SheetButton
import net.ankio.auto.ui.screen.sheet.editorInputSpec
import net.ankio.auto.utils.PrefManager
import net.ankio.theme.compat.ThemeTextField

/** 单输入框弹窗（Compose 内容）；setMessage 设置初始文本，API 与旧版一致 */
class EditorDialogBuilder internal constructor(context: Context) : BottomSheetDialogBuilder(context) {
    private var input by mutableStateOf("")
    private var hint by mutableStateOf("")
    private var inputType by mutableStateOf(InputType.TYPE_CLASS_TEXT)
    private var multiLine by mutableStateOf(false)
    private var minLines = 1
    private var maxLines = Int.MAX_VALUE

    fun setHint(text: String) = apply { hint = text }
    fun setHint(textId: Int) = apply { setHint(ctx.getString(textId)) }
    fun setInputType(inputType: Int) = apply { this.inputType = inputType }
    fun setMultiLine(multiLine: Boolean = true, minLines: Int = 8, maxLines: Int = Int.MAX_VALUE) =
        apply { this.multiLine = multiLine; this.minLines = minLines; this.maxLines = maxLines }

    override fun setTitle(title: String): EditorDialogBuilder = apply { super.setTitle(title) }
    override fun setTitleInt(title: Int): EditorDialogBuilder = apply { super.setTitleInt(title) }
    override fun setNegativeButton(text: String, listener: SheetListener?): EditorDialogBuilder = apply { super.setNegativeButton(text, listener) }
    override fun setNegativeButton(textId: Int, listener: SheetListener?): EditorDialogBuilder = apply { super.setNegativeButton(textId, listener) }
    override fun setMessage(messageId: Int): EditorDialogBuilder = setMessage(ctx.getString(messageId))
    /** 设置输入框初始内容（不作为消息文本显示） */
    override fun setMessage(message: String): EditorDialogBuilder = apply { input = message }

    fun setEditorPositiveButton(text: Int, listener: ((String) -> Unit)?) = setEditorPositiveButton(ctx.getString(text), listener)
    fun setEditorPositiveButton(text: String, listener: ((String) -> Unit)?): EditorDialogBuilder =
        apply { positive = SheetButton(text) { listener?.invoke(input); dismiss() } }

    fun getText(): String = input

    @Composable
    override fun Body() {
        val spec = editorInputSpec(inputType, PrefManager.debugMode)
        ThemeTextField(
            value = input, onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth().testTag("editor_input"),
            label = hint,
            keyboardOptions = spec.keyboard,
            visualTransformation = if (spec.masked) PasswordVisualTransformation() else VisualTransformation.None,
            singleLine = !multiLine,
            minLines = if (multiLine) minLines else 1,
            maxLines = if (multiLine) maxLines else 1,
        )
    }
}
