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

import androidx.compose.runtime.Composable

/**
 * AutoTheme 包装器。
 * 从 [ThemeSettings] 获取 AppSettings，需已调用 [ThemeSettings.init]。
 */
@Composable
fun AutoTheme(
    appSettings: AppSettings? = null,
    uiMode: UiMode = LocalUiMode.current,
    content: @Composable () -> Unit
) {
    val settings = appSettings ?: ThemeSettings.getAppSettings()
    AutoThemeCore(appSettings = settings, uiMode = uiMode, content = content)
}
