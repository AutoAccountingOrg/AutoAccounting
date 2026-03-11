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

import android.content.res.Configuration
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.tooling.preview.PreviewParameterProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

private val previewSeed = seedColorFromThemeKey("MATERIAL_DEFAULT")

/** 主题预览配置，供 @PreviewAll 使用 */
data class ThemePreviewConfig(
    val name: String,
    val appSettings: AppSettings,
    val darkConfig: Boolean
) {
    override fun toString() = name
}

/** 4 种 ColorMode 预览（Light/Dark/MonetLight/MonetDark），跟随系统不预览 */
class ThemePreviewParameterProvider : PreviewParameterProvider<ThemePreviewConfig> {
    override val values = sequenceOf(
        ThemePreviewConfig("Light", AppSettings(ColorMode.LIGHT, previewSeed), false),
        ThemePreviewConfig("Dark", AppSettings(ColorMode.DARK, previewSeed), true),
        ThemePreviewConfig("MonetLight", AppSettings(ColorMode.MONET_LIGHT, previewSeed), false),
        ThemePreviewConfig("MonetDark", AppSettings(ColorMode.MONET_DARK, previewSeed), true),
    )
}

/**
 * 4 种主题预览的注解，可在任意页面使用。
 *
 * 用法：
 * ```
 * @PreviewAll
 * @Composable
 * fun XxxPreview(
 *     @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
 * ) {
 *     PreviewAllThemes(config) { XxxContent() }
 * }
 * ```
 */
@Preview(showSystemUi = true)
annotation class PreviewAll

/**
 * 主题预览包装器，根据 config 提供正确的 Configuration 和 AutoTheme。
 *
 * 供带 @PreviewAll 的预览 Composable 使用。
 */
@Composable
fun PreviewAllThemes(
    config: ThemePreviewConfig,
    content: @Composable () -> Unit
) {
    val baseConfig = LocalConfiguration.current
    val overrideConfig = Configuration(baseConfig).apply {
        uiMode = if (config.darkConfig) Configuration.UI_MODE_NIGHT_YES
        else Configuration.UI_MODE_NIGHT_NO
    }
    CompositionLocalProvider(LocalConfiguration provides overrideConfig) {
        AutoTheme(appSettings = config.appSettings) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MiuixTheme.colorScheme.background)
            ) {
                content()
            }
        }
    }
}

/** 亮色 + 暗色预览，供其他 Screen 使用 */
@Preview(name = "Light", showSystemUi = true)
@Preview(name = "Dark", showSystemUi = true, uiMode = Configuration.UI_MODE_NIGHT_YES)
annotation class PreviewLightDark


