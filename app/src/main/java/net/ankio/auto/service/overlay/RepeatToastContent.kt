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
package net.ankio.auto.service.overlay

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeText

object RepeatToastTags {
    const val MESSAGE = "repeat_toast_message"
    const val ACTION = "repeat_toast_action"
}

/** 重复账单悬浮提示：胶囊底 + 信息图标 + 文案 + 可选动作（空字符串隐藏） */
@Composable
fun RepeatToastContent(message: String, action: String, onAction: () -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Row(
        Modifier.background(c.secondaryContainer, RoundedCornerShape(999.dp))
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Image(
            painterResource(R.drawable.ic_info), null, Modifier.size(24.dp),
            colorFilter = ColorFilter.tint(c.onPrimaryContainer),
        )
        Spacer(Modifier.width(8.dp))
        ThemeText(message, t.body1, c.onPrimaryContainer, Modifier.weight(1f, fill = false).testTag(RepeatToastTags.MESSAGE))
        if (action.isNotEmpty()) {
            Spacer(Modifier.width(12.dp))
            ThemeText(
                action, t.body2, c.primary,
                Modifier.testTag(RepeatToastTags.ACTION).clickable(onClick = onAction)
                    .padding(start = 8.dp, end = 6.dp),
            )
        }
    }
}
