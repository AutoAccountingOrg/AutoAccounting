/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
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

package net.ankio.auto.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.SchemeTonalSpot

/**
 * 额外业务色。
 *
 * 它们不属于标准 Material 3 token，但业务层会直接使用。
 * 既然 Compose 主题要独立，就把这些颜色也收回到代码里统一维护。
 */
@Immutable
data class AppExtraColors(
    val info: Color,
    val danger: Color,
    val success: Color,
    val dangerBackground: Color,
    val successBackground: Color
)

/**
 * 保留设置值与种子色的映射关系。
 *
 * 名称与现有 `PrefManager.themeColor` 一致，避免迁移后用户已有配置失效。
 */
private val themeSeedMap = linkedMapOf(
    "MATERIAL_DEFAULT" to 0xFF6750A4.toInt(),
    "MATERIAL_SAKURA" to 0xFFFF9CA8.toInt(),
    "MATERIAL_RED" to 0xFFF44336.toInt(),
    "MATERIAL_PINK" to 0xFFE91E63.toInt(),
    "MATERIAL_PURPLE" to 0xFF9C27B0.toInt(),
    "MATERIAL_DEEP_PURPLE" to 0xFF673AB7.toInt(),
    "MATERIAL_INDIGO" to 0xFF3F51B5.toInt(),
    "MATERIAL_BLUE" to 0xFF2196F3.toInt(),
    "MATERIAL_LIGHT_BLUE" to 0xFF03A9F4.toInt(),
    "MATERIAL_CYAN" to 0xFF00BCD4.toInt(),
    "MATERIAL_TEAL" to 0xFF009688.toInt(),
    "MATERIAL_GREEN" to 0xFF4FAF50.toInt(),
    "MATERIAL_LIGHT_GREEN" to 0xFF8BC3A4.toInt(),
    "MATERIAL_LIME" to 0xFFCDDC39.toInt(),
    "MATERIAL_YELLOW" to 0xFFFFEB3B.toInt(),
    "MATERIAL_AMBER" to 0xFFFFC107.toInt(),
    "MATERIAL_ORANGE" to 0xFFFF9800.toInt(),
    "MATERIAL_DEEP_ORANGE" to 0xFFFF5722.toInt(),
    "MATERIAL_BROWN" to 0xFF795548.toInt(),
    "MATERIAL_BLUE_GREY" to 0xFF607D8F.toInt()
)

/**
 * 给设置页或 Compose 预览用的候选主色列表。
 */
val keyColorOptions: List<Int> = themeSeedMap.values.toList()

/**
 * 将 Android ARGB Int 转为 Compose Color。
 */
fun Int.toComposeColor(): Color = Color(this)

/**
 * 根据设置值解析种子色。
 *
 * 这里不接受花里胡哨的特殊情况。
 * 未知值直接回退默认主题色。
 */
fun seedColorFromThemeKey(themeKey: String): Int {
    return themeSeedMap[themeKey] ?: themeSeedMap.getValue("MATERIAL_DEFAULT")
}

/**
 * 使用 Material 自带的色彩算法从种子色生成 `ColorScheme`。
 *
 * 参考 KernelSU 的设计思路：主题由“深浅模式 + key color”驱动。
 * 这里不引入额外第三方库，直接使用 Material 自带 utilities。
 */
fun colorSchemeFromSeed(
    seedColor: Int,
    darkTheme: Boolean,
    pureBlack: Boolean
): ColorScheme {
    val scheme = SchemeTonalSpot(Hct.fromInt(seedColor), darkTheme, 0.0)

    val baseScheme = ColorScheme(
        primary = scheme.primary.toComposeColor(),
        onPrimary = scheme.onPrimary.toComposeColor(),
        primaryContainer = scheme.primaryContainer.toComposeColor(),
        onPrimaryContainer = scheme.onPrimaryContainer.toComposeColor(),
        inversePrimary = scheme.inversePrimary.toComposeColor(),
        secondary = scheme.secondary.toComposeColor(),
        onSecondary = scheme.onSecondary.toComposeColor(),
        secondaryContainer = scheme.secondaryContainer.toComposeColor(),
        onSecondaryContainer = scheme.onSecondaryContainer.toComposeColor(),
        tertiary = scheme.tertiary.toComposeColor(),
        onTertiary = scheme.onTertiary.toComposeColor(),
        tertiaryContainer = scheme.tertiaryContainer.toComposeColor(),
        onTertiaryContainer = scheme.onTertiaryContainer.toComposeColor(),
        background = scheme.background.toComposeColor(),
        onBackground = scheme.onBackground.toComposeColor(),
        surface = scheme.surface.toComposeColor(),
        onSurface = scheme.onSurface.toComposeColor(),
        surfaceVariant = scheme.surfaceVariant.toComposeColor(),
        onSurfaceVariant = scheme.onSurfaceVariant.toComposeColor(),
        surfaceTint = scheme.surfaceTint.toComposeColor(),
        inverseSurface = scheme.inverseSurface.toComposeColor(),
        inverseOnSurface = scheme.inverseOnSurface.toComposeColor(),
        error = scheme.error.toComposeColor(),
        onError = scheme.onError.toComposeColor(),
        errorContainer = scheme.errorContainer.toComposeColor(),
        onErrorContainer = scheme.onErrorContainer.toComposeColor(),
        outline = scheme.outline.toComposeColor(),
        outlineVariant = scheme.outlineVariant.toComposeColor(),
        scrim = scheme.scrim.toComposeColor(),
        surfaceBright = scheme.surfaceBright.toComposeColor(),
        surfaceDim = scheme.surfaceDim.toComposeColor(),
        surfaceContainer = scheme.surfaceContainer.toComposeColor(),
        surfaceContainerHigh = scheme.surfaceContainerHigh.toComposeColor(),
        surfaceContainerHighest = scheme.surfaceContainerHighest.toComposeColor(),
        surfaceContainerLow = scheme.surfaceContainerLow.toComposeColor(),
        surfaceContainerLowest = scheme.surfaceContainerLowest.toComposeColor()
    )

    if (!darkTheme || !pureBlack) {
        return baseScheme
    }

    /**
     * 纯黑模式只覆盖关键表面层级。
     *
     * 这样既保留种子色的语义关系，也能得到真正的 AMOLED 纯黑背景。
     */
    return baseScheme.copy(
        background = Color.Black,
        surface = Color.Black,
        surfaceDim = Color.Black,
        surfaceBright = Color(0xFF121212),
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF050505),
        surfaceContainer = Color(0xFF0A0A0A),
        surfaceContainerHigh = Color(0xFF101010),
        surfaceContainerHighest = Color(0xFF161616)
    )
}

/**
 * 返回业务扩展色。
 *
 * 这些颜色原本散在资源里，现在直接变成 Compose 主题的一部分。
 */
fun appExtraColors(darkTheme: Boolean): AppExtraColors {
    return if (darkTheme) {
        AppExtraColors(
            info = Color(0xFF3B71CA),
            danger = Color(0xFFDC4C64),
            success = Color(0xFF14A44D),
            dangerBackground = Color(0x26DC4C64),
            successBackground = Color(0x2614A44D)
        )
    } else {
        AppExtraColors(
            info = Color(0xFF155FDA),
            danger = Color(0xFFE52544),
            success = Color(0xFF189D4C),
            dangerBackground = Color(0x1AE52544),
            successBackground = Color(0x1A189D4C)
        )
    }
}
