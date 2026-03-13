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

package net.ankio.theme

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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController as MiuixThemeController

/** CompositionLocal：当前 ColorMode 值，供 isInDarkTheme 等使用 */
val LocalColorMode = staticCompositionLocalOf { 0 }

/** CompositionLocal：是否启用模糊效果 */
val LocalEnableBlur = staticCompositionLocalOf { true }

/** CompositionLocal：是否启用浮动底栏 */
val LocalEnableFloatingBottomBar = staticCompositionLocalOf { false }

/** CompositionLocal：浮动底栏是否启用模糊 */
val LocalEnableFloatingBottomBarBlur = staticCompositionLocalOf { true }

/** Compose 侧业务扩展色的 CompositionLocal */
private val LocalAppExtraColors = staticCompositionLocalOf<AppExtraColors> {
    error("AppExtraColors 未通过 AutoTheme 初始化")
}

/** 判断当前是否处于深色主题：1/4 强制浅色，2/5/6 强制深色，其余跟随系统 */
@Composable
@ReadOnlyComposable
fun isInDarkTheme(): Boolean = when (LocalColorMode.current) {
    1, 4 -> false
    2, 5, 6 -> true
    else -> isSystemInDarkTheme()
}

/**
 * Compose 主题核心，根据 uiMode 切换 Miuix / Material。
 * 业务层通过 ThemeController + AutoTheme 包装器调用。
 *
 * @param appSettings 主题配置（必填）
 * @param uiMode 当前 UI 风格
 */
@Composable
fun AutoThemeCore(
    appSettings: AppSettings,
    uiMode: UiMode = LocalUiMode.current,
    content: @Composable () -> Unit
) {
    val colorModeValue = appSettings.colorMode.value
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = appSettings.colorMode.isDark ||
            (appSettings.colorMode.isSystem && systemDarkTheme)
    val extraColors = remember(darkTheme) { appExtraColors(darkTheme) }

    CompositionLocalProvider(
        LocalColorMode provides colorModeValue,
        LocalAppExtraColors provides extraColors
    ) {
        when (uiMode) {
            UiMode.Miuix -> MiuixAutoTheme(appSettings = appSettings, content = content)
            UiMode.Material -> MaterialAutoTheme(appSettings = appSettings, content = content)
        }
    }
}

/** Miuix 主题分支，对齐 KSU MiuixKernelSUTheme */
@Composable
private fun MiuixAutoTheme(
    appSettings: AppSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme =
        appSettings.colorMode.isDark || (appSettings.colorMode.isSystem && systemDarkTheme)
    val useDynamicColor = appSettings.keyColor == 0

    val colorScheme = remember(useDynamicColor, darkTheme, appSettings.keyColor) {
        when {
            useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            else -> colorSchemeFromSeed(appSettings.keyColor, darkTheme)
        }
    }

    val colorSchemeMode = when (appSettings.colorMode) {
        ColorMode.SYSTEM -> ColorSchemeMode.System
        ColorMode.LIGHT -> ColorSchemeMode.Light
        ColorMode.DARK -> ColorSchemeMode.Dark
        ColorMode.MONET_SYSTEM -> ColorSchemeMode.MonetSystem
        ColorMode.MONET_LIGHT -> ColorSchemeMode.MonetLight
        ColorMode.MONET_DARK, ColorMode.DARK_AMOLED -> ColorSchemeMode.MonetDark
    }

    val miuixController = remember(colorSchemeMode, darkTheme, appSettings.keyColor) {
        MiuixThemeController(
            colorSchemeMode = colorSchemeMode,
            keyColor = if (appSettings.keyColor == 0) null else Color(appSettings.keyColor),
            isDark = darkTheme
        )
    }

    MiuixTheme(controller = miuixController) {
        LaunchedEffect(darkTheme) {
            (context as? Activity)?.window?.let { window ->
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !darkTheme
                    isAppearanceLightNavigationBars = !darkTheme
                }
            }
        }
        MaterialTheme(
            colorScheme = colorScheme,
            shapes = appShapes(),
            typography = AppTypography,
            content = content
        )
    }
}

/** Material 主题分支，纯 Material3，无 Miuix 依赖 */
@Composable
private fun MaterialAutoTheme(
    appSettings: AppSettings,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme =
        appSettings.colorMode.isDark || (appSettings.colorMode.isSystem && systemDarkTheme)
    val useDynamicColor = appSettings.keyColor == 0

    val colorScheme = remember(useDynamicColor, darkTheme, appSettings.keyColor) {
        when {
            useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            }

            else -> colorSchemeFromSeed(appSettings.keyColor, darkTheme)
        }
    }

    LaunchedEffect(darkTheme) {
        (context as? Activity)?.window?.let { window ->
            WindowInsetsControllerCompat(window, window.decorView).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        shapes = appShapes(),
        typography = AppTypography,
        content = content
    )
}

/** Compose 侧扩展色访问器，用法：AutoThemeTokens.extraColors.error.text */
@Stable
object AutoThemeTokens {
    val extraColors: AppExtraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAppExtraColors.current
}
