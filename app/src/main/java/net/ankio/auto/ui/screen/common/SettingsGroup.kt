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

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.settings.SettingCardPosition
import net.ankio.theme.settings.ThemeSectionHeader

/** 第 [index] 项在 [count] 项分组里的圆角位置 */
fun positionOf(index: Int, count: Int): SettingCardPosition = when {
    count <= 1 -> SettingCardPosition.Single
    index == 0 -> SettingCardPosition.First
    index == count - 1 -> SettingCardPosition.Last
    else -> SettingCardPosition.Middle
}

/** 分组：标题 + 按位置渲染的条目，替代 PreferenceCategory */
@Composable
fun <T> SettingsGroup(title: String?, items: List<T>, item: @Composable (T, SettingCardPosition) -> Unit) {
    title?.let { ThemeSectionHeader(it) }
    items.forEachIndexed { i, t -> item(t, positionOf(i, items.size)) }
}

@Composable
fun ResIcon(res: Int) {
    ThemeIcon(res, null, modifier = Modifier.size(24.dp), tint = AnkioTheme.colorScheme.onSurfaceVariant)
}
