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

package net.ankio.auto.testing

import androidx.compose.runtime.Composable
import androidx.test.core.app.ApplicationProvider
import net.ankio.theme.AppSettings
import net.ankio.theme.AutoTheme
import net.ankio.theme.ColorMode
import net.ankio.theme.ThemeSettings

/**
 * Compose UI 测试的统一主题包装。
 * 使用固定的 [AppSettings]，避免依赖真实偏好；ThemeSettings 仍需 init 供组件内部读取。
 */
@Composable
fun TestTheme(content: @Composable () -> Unit) {
    ThemeSettings.init(ApplicationProvider.getApplicationContext())
    AutoTheme(appSettings = AppSettings(ColorMode.LIGHT, keyColor = 0)) { content() }
}
