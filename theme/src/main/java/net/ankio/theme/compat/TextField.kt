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

package net.ankio.theme.compat

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material3.OutlinedTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import net.ankio.theme.AnkioTheme
import net.ankio.theme.LocalUiMode
import net.ankio.theme.UiMode
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField

/**
 * 文本输入框兼容层。
 * Material 使用 OutlinedTextField（value/onValueChange），Miuix 使用 TextFieldState。
 * 统一使用 value + onValueChange API，Miuix 内部同步为 TextFieldState。
 */
@Composable
fun ThemeTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
    readOnly: Boolean = false,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    textStyle: TextStyle = AnkioTheme.textStyles.main,
) {
    when (LocalUiMode.current) {
        UiMode.Material -> OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            label = if (label.isNotEmpty()) ({ androidx.compose.material3.Text(label) }) else null,
            enabled = enabled,
            readOnly = readOnly,
            leadingIcon = leadingIcon,
            trailingIcon = trailingIcon,
            textStyle = textStyle,
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AnkioTheme.colorScheme.primary,
                unfocusedBorderColor = AnkioTheme.colorScheme.outline,
                focusedLabelColor = AnkioTheme.colorScheme.primary,
                unfocusedLabelColor = AnkioTheme.colorScheme.onSurfaceVariant,
                cursorColor = AnkioTheme.colorScheme.primary,
                focusedTextColor = AnkioTheme.colorScheme.onSurface,
                unfocusedTextColor = AnkioTheme.colorScheme.onSurface,
            ),
        )

        UiMode.Miuix -> {
            val state = rememberTextFieldState(initialText = value)
            LaunchedEffect(value) {
                if (state.text.toString() != value) {
                    state.setTextAndPlaceCursorAtEnd(value)
                }
            }
            LaunchedEffect(state.text) {
                val current = state.text.toString()
                if (current != value) {
                    onValueChange(current)
                }
            }
            MiuixTextField(
                state = state,
                modifier = modifier,
                label = label,
                enabled = enabled,
                readOnly = readOnly,
                textStyle = textStyle,
                leadingIcon = leadingIcon,
                trailingIcon = trailingIcon,
                backgroundColor = AnkioTheme.colorScheme.secondaryContainer,
                labelColor = AnkioTheme.colorScheme.onSecondaryContainer,
                borderColor = AnkioTheme.colorScheme.primary,
            )
        }
    }
}
