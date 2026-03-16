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

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.ankio.theme.AnkioTheme
import net.ankio.theme.LocalUiMode
import net.ankio.theme.UiMode
import top.yukonga.miuix.kmp.basic.Card as MiuixCard
import top.yukonga.miuix.kmp.basic.CardDefaults as MiuixCardDefaults
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * Card：Miuix 用 Miuix Card，Material 用 Material Card。
 * 统一暴露平台无关的语义参数，内部映射到不同实现。
 *
 * @param onClick 点击回调，null 时卡片不可点击
 */
@Composable
fun ThemeCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    containerColor: Color = AnkioTheme.colorScheme.surfaceContainerLow,
    contentColor: Color = AnkioTheme.colorScheme.onSurface,
    elevation: Dp = 0.dp,
    border: BorderStroke? = null,
    cornerRadius: Dp = 12.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val materialColors = CardDefaults.cardColors(
        containerColor = containerColor,
        contentColor = contentColor,
    )
    val materialElevation = CardDefaults.cardElevation(defaultElevation = elevation)

    when (LocalUiMode.current) {
        UiMode.Material -> if (onClick != null) {
            Card(
                onClick = onClick,
                modifier = modifier,
                shape = shape,
                colors = materialColors,
                elevation = materialElevation,
                border = border,
                content = content
            )
        } else {
            Card(
                modifier = modifier,
                shape = shape,
                colors = materialColors,
                elevation = materialElevation,
                border = border,
                content = content
            )
        }

        UiMode.Miuix -> {
            val miuixColors = MiuixCardDefaults.defaultColors(
                color = containerColor,
                contentColor = contentColor,
            )
            if (onClick != null) {
                MiuixCard(
                    modifier = modifier,
                    colors = miuixColors,
                    cornerRadius = cornerRadius,
                    pressFeedbackType = PressFeedbackType.Sink,
                    showIndication = true,
                    onClick = onClick,
                    content = content
                )
            } else {
                MiuixCard(
                    modifier = modifier,
                    colors = miuixColors,
                    cornerRadius = cornerRadius,
                    content = content
                )
            }
        }
    }
}
