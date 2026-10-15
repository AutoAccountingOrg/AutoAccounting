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

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.intro.ai.AiSettingsForm
import net.ankio.auto.ui.screen.intro.ai.AiViewModel
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeTopAppBar

/**
 * AI 配置页 —— 复用引导页的 [AiSettingsForm] / [AiViewModel]。
 * 与旧版一致：仅在测试连接成功后写入配置。
 */
class AiConfigFragment : ComposeFragment() {
    @Composable
    override fun Content() {
        val vm = viewModel<AiViewModel>()
        Column(Modifier.fillMaxSize()) {
            ThemeTopAppBar(
                title = stringResource(R.string.setting_title_ai_config),
                navigationIcon = {
                    ThemeIconButton(onClick = ::navigateUp) {
                        ThemeIcon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.a11y_back), tint = AnkioTheme.colorScheme.onSurface)
                    }
                },
            )
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
                AiSettingsForm(vm = vm)
            }
        }
    }
}
