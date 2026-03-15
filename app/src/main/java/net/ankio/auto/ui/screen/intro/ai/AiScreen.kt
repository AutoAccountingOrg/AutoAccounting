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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.BuildConfig
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeTextField
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeSurface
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
        provider = aiVm.provider,
        token = aiVm.token,
        apiUri = aiVm.apiUri,
        model = aiVm.model,
        providerList = aiVm.providerList,
        models = aiVm.models,
        tokenErrorResId = aiVm.tokenErrorResId,
        testResult = aiVm.testResult,
        isLoading = aiVm.isLoading,
        onProviderChange = { aiVm.updateProvider(it) },
        onTokenChange = { aiVm.updateToken(it) },
        onApiUriChange = { aiVm.updateApiUri(it) },
        onModelChange = { aiVm.updateModel(it) },
        onFetchModels = { aiVm.fetchModels() },
        onTestTextAi = { aiVm.testTextAi() },
        onTestVisionAi = { aiVm.testVisionAi() },
        onOpenGetTokenUrl = { aiVm.openGetTokenUrl() },
        onBack = onBack,
        onNext = onNext,
    )
}

/** 纯 UI 层，供 AiScreen 与 Preview 复用 */
@Composable
private fun AiScreenContent(
    provider: String,
    token: String,
    apiUri: String,
    model: String,
    providerList: List<String>,
    models: List<String>,
    tokenErrorResId: Int?,
    testResult: AiTestResult?,
    isLoading: Boolean,
    onProviderChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onApiUriChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onFetchModels: () -> Unit,
    onTestTextAi: () -> Unit,
    onTestVisionAi: () -> Unit,
    onOpenGetTokenUrl: () -> Unit,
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
                ProviderDropdown(
                    value = provider,
                    options = providerList,
                    onValueChange = onProviderChange,
                    label = stringResource(R.string.ai_provider_hint)
                )
                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemeTextField(
                        value = token,
                        onValueChange = onTokenChange,
                        label = stringResource(R.string.ai_token_hint),
                        modifier = Modifier.weight(1f),
                        isError = tokenErrorResId != null,
                        supportingText = tokenErrorResId?.let { { Text(stringResource(it)) } },
                        visualTransformation = if (BuildConfig.DEBUG) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    )
                    ThemeIconButton(onClick = onOpenGetTokenUrl) {
                        ThemeIcon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = stringResource(R.string.ai_get_token),
                            tint = colors.primary
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))

                ThemeTextField(
                    value = apiUri,
                    onValueChange = onApiUriChange,
                    label = stringResource(R.string.setting_bill_one_api_uri),
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ModelDropdown(
                        value = model,
                        options = models,
                        onValueChange = onModelChange,
                        label = stringResource(R.string.ai_model_hint),
                        modifier = Modifier.weight(1f)
                    )
                    ThemeIconButton(onClick = onFetchModels) {
                        ThemeIcon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            tint = colors.primary
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ThemePrimaryButton(
                        onClick = onTestTextAi,
                        modifier = Modifier.weight(1f)
                    ) {
                        ThemeIcon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colors.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        ThemeText(
                            text = stringResource(R.string.ai_test_text),
                            style = AnkioTheme.textStyles.button,
                            color = colors.onPrimary
                        )
                    }
                    ThemePrimaryButton(
                        onClick = onTestVisionAi,
                        modifier = Modifier.weight(1f)
                    ) {
                        ThemeIcon(
                            imageVector = Icons.Filled.SmartToy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = colors.onPrimary
                        )
                        Spacer(Modifier.width(8.dp))
                        ThemeText(
                            text = stringResource(R.string.ai_test_vision),
                            style = AnkioTheme.textStyles.button,
                            color = colors.onPrimary
                        )
                    }
                }

                AnimatedVisibility(visible = testResult != null) {
                    Column(modifier = Modifier.padding(top = 16.dp)) {
                        ThemeSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp)),
                            shape = RoundedCornerShape(12.dp),
                            color = colors.surfaceContainerHigh
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                ThemeText(
                                    text = stringResource(R.string.ai_test_result),
                                    style = AnkioTheme.textStyles.body1,
                                    color = when (testResult) {
                                        is AiTestResult.Success -> colors.primary
                                        is AiTestResult.Failed, is AiTestResult.NoConfig -> colors.error
                                        null -> colors.onSurface
                                    }
                                )
                                Spacer(Modifier.height(8.dp))
                                ThemeText(
                                    text = when (val r = testResult) {
                                        is AiTestResult.NoConfig -> stringResource(R.string.ai_test_no_config)
                                        is AiTestResult.Success -> stringResource(R.string.ai_test_success_message) + "\n\n" + r.response
                                        is AiTestResult.Failed -> stringResource(
                                            R.string.ai_test_failed_message,
                                            r.error
                                        )

                                        null -> ""
                                    },
                                    style = AnkioTheme.textStyles.body1,
                                    color = colors.onSurface.copy(alpha = 0.72f)
                                )
                            }
                        }
                    }
                }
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
                androidx.compose.material3.CircularProgressIndicator(color = colors.primary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProviderDropdown(
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    label: String
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        ThemeTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = label,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        androidx.compose.material3.DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onValueChange(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ModelDropdown(
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        ThemeTextField(
            value = value,
            onValueChange = { onValueChange(it) },
            label = label,
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
            },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        androidx.compose.material3.DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(opt) },
                    onClick = {
                        onValueChange(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}

/** AI 设置页预览：复用 AiScreenContent，仅传入示例数据 */
@PreviewAll
@Composable
private fun AiScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) {
        AiScreenContent(
            provider = "OpenAI",
            token = "sk-***",
            apiUri = "https://api.openai.com/v1",
            model = "gpt-4o",
            providerList = listOf("OpenAI", "Anthropic", "DeepSeek"),
            models = listOf("gpt-4o", "gpt-4o-mini"),
            tokenErrorResId = null,
            testResult = null,
            isLoading = false,
            onProviderChange = {},
            onTokenChange = {},
            onApiUriChange = {},
            onModelChange = {},
            onFetchModels = {},
            onTestTextAi = {},
            onTestVisionAi = {},
            onOpenGetTokenUrl = {},
            onBack = {},
            onNext = {},
        )
    }
}
