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
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowInsetsControllerCompat
import net.ankio.auto.utils.PrefManager
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController as MiuixThemeController

/**
 * 颜色模式：6 种，对应设置页选项。
 *
 * 0: 跟随系统(MIUI), 1: 浅色(MIUI), 2: 深色(MIUI)
 * 3: 跟随系统(Monet), 4: 浅色(Monet), 5: 深色(Monet)
 */
enum class ColorMode(val value: Int) {
    SYSTEM(0),
    LIGHT(1),
    DARK(2),
    MONET_SYSTEM(3),
    MONET_LIGHT(4),
    MONET_DARK(5);

    companion object {
        fun fromValue(value: Int) = entries.find { it.value == value } ?: SYSTEM
    }

    val isSystem: Boolean get() = value == 0 || value == 3
    val isDark: Boolean get() = value == 2 || value == 5
    val isMonet: Boolean get() = value >= 3
}

/** 主题配置：颜色模式 + 强调色（0=跟随系统动态色，否则为种子色 ARGB） */
data class AppSettings(
    val colorMode: ColorMode,
    val keyColor: Int,
)

/**
 * 主题控制器，从 PrefManager 读取配置。
 */
object ThemeController {
    fun getAppSettings(): AppSettings {
        val colorMode = ColorMode.fromValue(PrefManager.colorMode)
        val keyColor =
            if (PrefManager.followSystemAccent && com.google.android.material.color.DynamicColors.isDynamicColorAvailable())
                0 else seedColorFromThemeKey(PrefManager.themeColor)
        return AppSettings(colorMode, keyColor)
    }
}

/** CompositionLocal：当前 ColorMode 值，供 isInDarkTheme 等使用，对齐 KSU */
val LocalColorMode = staticCompositionLocalOf { 0 }

/** CompositionLocal：是否启用模糊效果，对齐 KSU */
val LocalEnableBlur = staticCompositionLocalOf { true }

/** CompositionLocal：是否启用浮动底栏，对齐 KSU */
val LocalEnableFloatingBottomBar = staticCompositionLocalOf { false }

/** CompositionLocal：浮动底栏是否启用模糊，对齐 KSU */
val LocalEnableFloatingBottomBarBlur = staticCompositionLocalOf { true }

/** Compose 侧业务扩展色的 CompositionLocal */
private val LocalAppExtraColors = staticCompositionLocalOf<AppExtraColors> {
    error("AppExtraColors 未通过 AutoTheme 初始化")
}

/** 判断当前是否处于深色主题：1/4 强制浅色，2/5 强制深色，其余跟随系统 */
@Composable
@ReadOnlyComposable
fun isInDarkTheme(): Boolean = when (LocalColorMode.current) {
    1, 4 -> false
    2, 5 -> true
    else -> isSystemInDarkTheme()
}

/** Compose 主题入口，统一使用 Miuix 组件 */
@Composable
fun AutoTheme(
    appSettings: AppSettings? = null,
    content: @Composable () -> Unit
) {
    val currentAppSettings = appSettings ?: ThemeController.getAppSettings()
    val colorModeValue = currentAppSettings.colorMode.value
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = currentAppSettings.colorMode.isDark ||
            (currentAppSettings.colorMode.isSystem && systemDarkTheme)
    val extraColors = remember(darkTheme) { appExtraColors(darkTheme) }

    CompositionLocalProvider(
        LocalColorMode provides colorModeValue,
        LocalAppExtraColors provides extraColors
    ) {
        MiuixAutoTheme(appSettings = currentAppSettings, content = content)
    }
}

/**
 * Miuix 主题分支，对齐 KSU MiuixKernelSUTheme。
 */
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
                val base =
                    if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(
                        context
                    )
                base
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
        ColorMode.MONET_DARK -> ColorSchemeMode.MonetDark
    }

    val miuixController = remember(colorSchemeMode, darkTheme, appSettings.keyColor) {
        MiuixThemeController(
            colorSchemeMode = colorSchemeMode,
            keyColor = if (appSettings.keyColor == 0) null else Color(appSettings.keyColor),
            isDark = darkTheme
        )
    }

    MiuixTheme(controller = miuixController) {
        /* 深色主题时状态栏/导航栏用浅色图标，浅色主题用深色图标 */
        LaunchedEffect(darkTheme) {
            (context as? Activity)?.window?.let { window ->
                WindowInsetsControllerCompat(window, window.decorView).apply {
                    isAppearanceLightStatusBars = darkTheme
                    isAppearanceLightNavigationBars = darkTheme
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
