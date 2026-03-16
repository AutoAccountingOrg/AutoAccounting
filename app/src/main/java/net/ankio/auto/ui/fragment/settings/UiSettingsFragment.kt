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

package net.ankio.auto.ui.fragment.settings

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import net.ankio.auto.R
import net.ankio.theme.AutoTheme
import net.ankio.theme.ThemeSettings
import net.ankio.theme.settings.UiSettingsOptions
import net.ankio.theme.settings.UiSettingsScreen

/**
 * 独立的 UI 设置 Fragment。
 * 使用 theme 库的 [UiSettingsScreen]，仅包含外观相关设置。
 */
class UiSettingsFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View {
        return ComposeView(requireContext()).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                val options = UiSettingsOptions(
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
                AutoTheme {
                    UiSettingsScreen(
                        options = options,
                        modifier = Modifier.fillMaxSize(),
                        onThemeChanged = {
                            AppCompatDelegate.setDefaultNightMode(ThemeSettings.colorModeToNightMode())
                            activity?.recreate()
                        },
                    )
                }
            }
        }
    }
}
