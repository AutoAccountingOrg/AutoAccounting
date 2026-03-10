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

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.utils.ThemeUtils

/**
 * Compose 侧业务扩展色的 CompositionLocal。
 */
private val LocalAppExtraColors = compositionLocalOf<AppExtraColors> {
    error("AppExtraColors 未通过 AutoTheme 初始化")
}

/**
 * Compose 主题入口。
 *
 * 设计参考 KernelSU 的 MaterialKernelSUTheme：
 * - 颜色完全由代码生成，不依赖 XML 主题覆盖层；
 * - 深色/浅色/纯黑/动态色 全部在 Compose 层决定；
 * - 设置仍然复用 PrefManager，保证与 View 侧配置一致。
 */
@Composable
fun AutoTheme(
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()

    /** 深色模式判断复用 ThemeUtils 的逻辑，确保和 View 侧行为一致 */
    val darkTheme = ThemeUtils.shouldUseDarkTheme(context)
    val pureBlack = PrefManager.blackDarkTheme && darkTheme
    val useDynamicColor = ThemeUtils.isSystemAccent

    val colorScheme = remember(useDynamicColor, darkTheme, pureBlack) {
        when {
            /** 跟随系统动态色（Android 12+） */
            useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                val base = if (darkTheme) {
                    dynamicDarkColorScheme(context)
                } else {
                    dynamicLightColorScheme(context)
                }
                if (pureBlack) {
                    base.copy(
                        background = androidx.compose.ui.graphics.Color.Black,
                        surface = androidx.compose.ui.graphics.Color.Black,
                        surfaceDim = androidx.compose.ui.graphics.Color.Black,
                        surfaceContainerLowest = androidx.compose.ui.graphics.Color.Black,
                        surfaceContainerLow = androidx.compose.ui.graphics.Color(0xFF050505),
                        surfaceContainer = androidx.compose.ui.graphics.Color(0xFF0A0A0A),
                        surfaceContainerHigh = androidx.compose.ui.graphics.Color(0xFF101010),
                        surfaceContainerHighest = androidx.compose.ui.graphics.Color(0xFF161616)
                    )
                } else {
                    base
                }
            }
            /** 非动态色：从种子色生成整套 ColorScheme */
            else -> {
                val seed = seedColorFromThemeKey(PrefManager.themeColor)
                colorSchemeFromSeed(seed, darkTheme, pureBlack)
            }
        }
    }

    val extraColors = remember(darkTheme) { appExtraColors(darkTheme) }
    val shapes = remember { appShapes() }

    /** 同步状态栏/导航栏外观 */
    LaunchedEffect(darkTheme) {
        val window = (context as? Activity)?.window ?: return@LaunchedEffect
        WindowInsetsControllerCompat(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(
        LocalAppExtraColors provides extraColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = shapes,
            typography = AppTypography,
            content = content
        )
    }
}

/**
 * Compose 侧扩展色访问器。
 *
 * 用法：`AutoThemeTokens.extraColors.danger`
 */
@Stable
object AutoThemeTokens {
    val extraColors: AppExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppExtraColors.current
}
