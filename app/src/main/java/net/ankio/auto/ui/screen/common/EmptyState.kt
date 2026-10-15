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

package net.ankio.auto.ui.screen.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText

object EmptyStateTags {
    const val ROOT = "empty:root"
    const val HINT = "empty:hint"
    const val ACTION = "empty:action"
}

/**
 * 统一空态：圆形图标 + 标题 + 可选说明 + 可选操作。
 * 内容贴近顶部（不在整屏居中），避免大片留白；[compact] 用于弹窗等小容器。
 */
@Composable
fun EmptyState(
    title: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Outlined.Inbox,
    hint: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    compact: Boolean = false,
) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Column(
        modifier.fillMaxWidth().testTag(EmptyStateTags.ROOT)
            .padding(horizontal = 32.dp, vertical = if (compact) 24.dp else 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(Modifier.size(if (compact) 48.dp else 64.dp).clip(CircleShape).background(c.surfaceContainerHigh), contentAlignment = Alignment.Center) {
            ThemeIcon(icon, null, tint = c.onSurfaceVariant, modifier = Modifier.size(if (compact) 24.dp else 30.dp))
        }
        ThemeText(title, t.body1, c.onSurface, Modifier.padding(top = 4.dp).testTag(ListTags.EMPTY))
        if (!hint.isNullOrBlank()) {
            ThemeText(hint, t.footnote1.copy(textAlign = TextAlign.Center), c.onSurfaceVariant, Modifier.testTag(EmptyStateTags.HINT))
        }
        if (actionLabel != null && onAction != null) {
            ThemeSecondaryButton(onAction, actionLabel, Modifier.padding(top = 8.dp).testTag(EmptyStateTags.ACTION))
        }
    }
}
