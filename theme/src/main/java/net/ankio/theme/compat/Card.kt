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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp
import net.ankio.theme.AnkioTheme
import net.ankio.theme.LocalUiMode
import net.ankio.theme.UiMode

/**
 * Card：Miuix 无独立 Card，用 ThemeSurface 模拟；Material 用 Card。
 *
 * @param onClick 点击回调，null 时卡片不可点击
 */
@Composable
fun ThemeCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: androidx.compose.material3.CardColors = CardDefaults.cardColors(),
    elevation: androidx.compose.material3.CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = AnkioTheme.colorScheme
    when (LocalUiMode.current) {
        UiMode.Material -> if (onClick != null) {
            Card(
                onClick = onClick,
                modifier = modifier,
                shape = shape,
                colors = colors,
                elevation = elevation,
                border = border,
                content = content
            )
        } else {
            Card(
                modifier = modifier,
                shape = shape,
                colors = colors,
                elevation = elevation,
                border = border,
                content = content
            )
        }

        UiMode.Miuix -> {
            val surfaceModifier = if (onClick != null) {
                modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onClick
                )
            } else modifier
            ThemeSurface(
                modifier = surfaceModifier,
                shape = shape,
                color = scheme.surfaceContainerLow,
                contentColor = scheme.onSurface,
                border = border,
                shadowElevation = 1.dp,
                content = { Column { content() } }
            )
        }
    }
}
