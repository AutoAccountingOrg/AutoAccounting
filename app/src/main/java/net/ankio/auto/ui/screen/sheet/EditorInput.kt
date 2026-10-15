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
package net.ankio.auto.ui.screen.sheet

import android.text.InputType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType

/** 由 Android InputType 推导 Compose 键盘类型与是否掩码（调试模式下密码明文显示） */
data class EditorInputSpec(val keyboard: KeyboardOptions, val masked: Boolean)

fun isPasswordInputType(inputType: Int): Boolean {
    val cls = inputType and InputType.TYPE_MASK_CLASS
    val v = inputType and InputType.TYPE_MASK_VARIATION
    return when (cls) {
        InputType.TYPE_CLASS_TEXT -> v == InputType.TYPE_TEXT_VARIATION_PASSWORD || v == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
        InputType.TYPE_CLASS_NUMBER -> v == InputType.TYPE_NUMBER_VARIATION_PASSWORD
        else -> false
    }
}

fun editorInputSpec(inputType: Int, debug: Boolean): EditorInputSpec {
    val pwd = isPasswordInputType(inputType)
    val number = inputType and InputType.TYPE_MASK_CLASS == InputType.TYPE_CLASS_NUMBER
    val kt = when {
        number && pwd -> KeyboardType.NumberPassword
        number -> if (inputType and InputType.TYPE_NUMBER_FLAG_DECIMAL != 0) KeyboardType.Decimal else KeyboardType.Number
        pwd -> KeyboardType.Password
        else -> KeyboardType.Text
    }
    return EditorInputSpec(KeyboardOptions(keyboardType = kt), pwd && !debug)
}
