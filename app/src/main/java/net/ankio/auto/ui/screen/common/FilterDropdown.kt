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

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeListPopupColumn
import net.ankio.theme.compat.ThemeListPopupItem
import net.ankio.theme.compat.ThemeSuperListPopup
import net.ankio.theme.compat.ThemeText

/**
 * 筛选下拉框：显示当前项文本，点击弹出列表。
 * [options] 在弹出时求值（可异步准备好后传入），替代 ListPopupUtilsGeneric。
 */
@Composable
fun <T> FilterDropdown(
    label: String,
    options: List<Pair<String, T>>,
    onSelect: (String, T) -> Unit,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit = {},
) {
    var open by remember { mutableStateOf(false) }
    val c = AnkioTheme.colorScheme
    val shape = RoundedCornerShape(8.dp)
    Box(modifier) {
        Row(
            Modifier.clip(shape).border(1.dp, c.outline.copy(alpha = 0.5f), shape)
                .clickable { onOpen(); open = true }.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeText(label, AnkioTheme.textStyles.body2, c.onSurface)
            ThemeIcon(Icons.Filled.ArrowDropDown, null, tint = c.onSurfaceVariant)
        }
        ThemeSuperListPopup(show = open, onDismissRequest = { open = false }) {
            ThemeListPopupColumn {
                options.forEach { (text, v) ->
                    ThemeListPopupItem(text = text, onClick = { open = false; onSelect(text, v) })
                }
            }
        }
    }
}
