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

package net.ankio.theme

import net.ankio.theme.R

/**
 * 主题色 key 到显示名称 string 资源 id 的映射。
 * 供 ThemeColorSelector 在 entries 为空时使用 theme 库自带的多语言名称。
 */
fun themeKeyToDisplayNameResId(themeKey: String): Int = when (themeKey) {
    "MATERIAL_DEFAULT" -> R.string.theme_color_default
    "MATERIAL_SAKURA" -> R.string.theme_color_sakura
    "MATERIAL_RED" -> R.string.theme_color_red
    "MATERIAL_PINK" -> R.string.theme_color_pink
    "MATERIAL_PURPLE" -> R.string.theme_color_purple
    "MATERIAL_DEEP_PURPLE" -> R.string.theme_color_deep_purple
    "MATERIAL_INDIGO" -> R.string.theme_color_indigo
    "MATERIAL_BLUE" -> R.string.theme_color_blue
    "MATERIAL_LIGHT_BLUE" -> R.string.theme_color_light_blue
    "MATERIAL_CYAN" -> R.string.theme_color_cyan
    "MATERIAL_TEAL" -> R.string.theme_color_teal
    "MATERIAL_GREEN" -> R.string.theme_color_green
    "MATERIAL_LIGHT_GREEN" -> R.string.theme_color_light_green
    "MATERIAL_LIME" -> R.string.theme_color_lime
    "MATERIAL_YELLOW" -> R.string.theme_color_yellow
    "MATERIAL_AMBER" -> R.string.theme_color_amber
    "MATERIAL_ORANGE" -> R.string.theme_color_orange
    "MATERIAL_DEEP_ORANGE" -> R.string.theme_color_deep_orange
    "MATERIAL_BROWN" -> R.string.theme_color_brown
    "MATERIAL_BLUE_GREY" -> R.string.theme_color_blue_grey
    else -> R.string.theme_color_default
}
