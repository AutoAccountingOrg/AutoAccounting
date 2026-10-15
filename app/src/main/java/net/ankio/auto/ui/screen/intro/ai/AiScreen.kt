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

package net.ankio.auto.ui.screen.intro.ai

import net.ankio.theme.compat.ThemeCircularProgressIndicator
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText

/**
 * 引导页 – AI 设置。
 *
 * 纯 Compose 实现：Provider、Token、API 地址、Model 表单，
 * 支持刷新模型、获取令牌、测试连接。
 */
@Composable
fun AiScreen(
    vm: net.ankio.auto.ui.screen.intro.IntroViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit,
    aiVm: AiViewModel = viewModel()
) {
    AiScreenContent(
        formContent = { AiSettingsForm(vm = aiVm) },
        isLoading = aiVm.isLoading,
        onBack = onBack,
        onNext = onNext,
    )
}

/** 纯 UI 层：标题、表单槽位、底部按钮。供 AiScreen 与 Preview 复用 */
@Composable
private fun AiScreenContent(
    formContent: @Composable () -> Unit,
    isLoading: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = AnkioTheme.colorScheme
    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(24.dp)
        ) {
            ThemeText(
                text = stringResource(R.string.ai_settings_title),
                style = AnkioTheme.textStyles.title1,
                color = colors.onBackground
            )
            Spacer(Modifier.height(8.dp))
            ThemeText(
                text = stringResource(R.string.ai_settings_subtitle),
                style = AnkioTheme.textStyles.body1,
                color = colors.onSurface.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                formContent()
            }

            Spacer(Modifier.height(24.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                ThemeSecondaryButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                    ThemeIcon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    ThemeText(
                        text = stringResource(R.string.action_back),
                        style = AnkioTheme.textStyles.button,
                        color = colors.onSurface
                    )
                }
                Spacer(Modifier.width(8.dp))
                ThemePrimaryButton(onClick = onNext, modifier = Modifier.weight(1f)) {
                    ThemeText(
                        text = stringResource(R.string.action_next),
                        style = AnkioTheme.textStyles.button,
                        color = colors.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    ThemeIcon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.onPrimary
                    )
                }
            }
        }

        if (isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.surface.copy(alpha = 0.5f)),
                contentAlignment = Alignment.Center
            ) {
                ThemeCircularProgressIndicator(color = colors.primary)
            }
        }
    }
}

/** AI 设置页预览：使用 AiSettingsFormContent 传入示例数据 */
@PreviewAll
@Composable
private fun AiScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) {
        AiScreenContent(
            formContent = {
                AiSettingsFormContent(
                    provider = "OpenAI",
                    token = "sk-***",
                    apiUri = "https://api.openai.com/v1",
                    model = "gpt-4o",
                    providerList = listOf("OpenAI", "Anthropic", "DeepSeek"),
                    models = listOf("gpt-4o", "gpt-4o-mini"),
                    tokenErrorResId = null,
                    testResult = null,
                    onProviderChange = {},
                    onTokenChange = {},
                    onApiUriChange = {},
                    onModelChange = {},
                    onProviderDropdownOpen = {},
                    onFetchModels = {},
                    onTestTextAi = {},
                    onTestVisionAi = {},
                    onOpenGetTokenUrl = {},
                )
            },
            isLoading = false,
            onBack = {},
            onNext = {},
        )
    }
}
