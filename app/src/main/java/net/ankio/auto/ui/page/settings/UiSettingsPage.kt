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

package net.ankio.auto.ui.page.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.utils.NightMode
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import net.ankio.auto.R
import net.ankio.theme.ThemeSettings
import net.ankio.theme.settings.UiSettingsOptions
import net.ankio.theme.settings.UiSettingsScreen

/**
 * 独立的 UI 设置页面。
 * 使用 theme 库的 [UiSettingsScreen]，仅包含外观相关设置。
 */
class UiSettingsPage : ComposePage() {

    @Composable
    override fun Content() {
        val options = remember {
            UiSettingsOptions(
                uiModeEntries = listOf(
                    "miuix" to getString(R.string.settings_ui_mode_miuix),
                    "material" to getString(R.string.settings_ui_mode_material),
                ),
                colorModeEntries = listOf(
                    0 to getString(R.string.color_mode_system_miui),
                    1 to getString(R.string.color_mode_light_miui),
                    2 to getString(R.string.color_mode_dark_miui),
                    3 to getString(R.string.color_mode_system_monet),
                    4 to getString(R.string.color_mode_light_monet),
                    5 to getString(R.string.color_mode_dark_monet),
                ),
                themeColorEntries = resources.getStringArray(R.array.color_values)
                    .zip(resources.getStringArray(R.array.color_texts))
                    .map { (k, v) -> k to v },
            )
        }
        // 与其它设置子页一致：带标题栏与返回
        net.ankio.auto.ui.screen.common.ListPage(getString(R.string.setting_title_appearance), ::navigateUp) {
            UiSettingsScreen(
                options = options,
                modifier = Modifier.fillMaxSize(),
                onThemeChanged = {
                    NightMode.apply(requireContext())
                    activity?.recreate()
                },
            )
        }
    }
}
