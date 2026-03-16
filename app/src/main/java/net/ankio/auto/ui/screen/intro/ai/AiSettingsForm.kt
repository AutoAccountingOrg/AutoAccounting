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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import net.ankio.auto.BuildConfig
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeListPopupColumn
import net.ankio.theme.compat.ThemeListPopupItem
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSuperListPopup
import net.ankio.theme.compat.ThemeSurface
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField

/**
 * AI 设置表单：Provider、Token、API 地址、Model、测试按钮及结果。
 *
 * 提炼为独立组件，供 AiScreen 使用。
 * Provider 下拉只读，Model 下拉可编辑且支持 ListPopup。
 */
@Composable
fun AiSettingsForm(
    vm: AiViewModel,
) {
    AiSettingsFormContent(
        provider = vm.provider,
        token = vm.token,
        apiUri = vm.apiUri,
        model = vm.model,
        providerList = vm.providerList,
        models = vm.models,
        tokenErrorResId = vm.tokenErrorResId,
        testResult = vm.testResult,
        onProviderChange = { vm.updateProvider(it) },
        onTokenChange = { vm.updateToken(it) },
        onApiUriChange = { vm.updateApiUri(it) },
        onModelChange = { vm.updateModel(it) },
        onFetchModels = { vm.fetchModels() },
        onTestTextAi = { vm.testTextAi() },
        onTestVisionAi = { vm.testVisionAi() },
        onOpenGetTokenUrl = { vm.openGetTokenUrl() },
    )
}

/**
 * 无状态表单内容，供 AiSettingsForm 与 Preview 复用。
 */
@Composable
internal fun AiSettingsFormContent(
    provider: String,
    token: String,
    apiUri: String,
    model: String,
    providerList: List<String>,
    models: List<String>,
    tokenErrorResId: Int?,
    testResult: AiTestResult?,
    onProviderChange: (String) -> Unit,
    onTokenChange: (String) -> Unit,
    onApiUriChange: (String) -> Unit,
    onModelChange: (String) -> Unit,
    onFetchModels: () -> Unit,
    onTestTextAi: () -> Unit,
    onTestVisionAi: () -> Unit,
    onOpenGetTokenUrl: () -> Unit,
) {
    val colors = AnkioTheme.colorScheme
    // 不在此处使用 verticalScroll，由父级 AiScreen 的 Column 统一处理滚动
    Column(modifier = Modifier.fillMaxWidth()) {
        ProviderListPopupField(
            value = provider,
            options = providerList,
            onValueChange = onProviderChange,
            label = stringResource(R.string.ai_provider_hint),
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
            ModelListPopupField(
                value = model,
                options = models,
                onValueChange = onModelChange,
                label = stringResource(R.string.ai_model_hint),
                modifier = Modifier.weight(1f),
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
}

/**
 * Provider 下拉：只读，点击打开 ThemeSuperListPopup 选择。
 * 与 Miuix 文档一致：ThemeSuperListPopup 与 ThemeTextField 为同一 Box 的直接兄弟，作为 anchor。
 */
@Composable
private fun ProviderListPopupField(
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    label: String,
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorHeightPx by remember { mutableStateOf(0) }

    Box(modifier = Modifier.fillMaxWidth()) {
        ThemeTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = label,
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() }
                ) { expanded = true }
                .onGloballyPositioned { anchorHeightPx = it.size.height },
            trailingIcon = {
                ThemeIconButton(onClick = {
                    expanded = true

                }) {
                    ThemeIcon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = AnkioTheme.colorScheme.onSurfaceVariant
                    )

                    // ThemeSuperListPopup 放置在 TrailingIcon 的 ThemeIconButton 内部，由图标按钮触发并承载弹窗
                    ThemeSuperListPopup(
                        show = expanded,
                        onDismissRequest = { expanded = false },
                        offset = IntOffset(0, anchorHeightPx),
                        maxHeight = 300.dp,
                        minWidth = 200.dp,
                        content = {
                            // key 确保 options 更新时（如 loadProviders 完成）Popup 内容能正确重组
                            key(options) {
                                ThemeListPopupColumn {
                                    if (options.isEmpty()) {
                                        ThemeListPopupItem(
                                            text = stringResource(R.string.ai_provider_empty),
                                            onClick = {},
                                        )
                                    } else {
                                        options.forEach { opt ->
                                            ThemeListPopupItem(
                                                text = opt,
                                                onClick = {
                                                    onValueChange(opt)
                                                    expanded = false
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            },
        )

    }
}

/**
 * Model 下拉：可编辑，支持手动输入，同时可点击展开 ThemeSuperListPopup 选择。
 * 与 Miuix 文档一致：ThemeSuperListPopup 与 ThemeTextField 为同一 Box 的直接兄弟。
 */
@Composable
private fun ModelListPopupField(
    value: String,
    options: List<String>,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var anchorHeightPx by remember { mutableStateOf(0) }

    Box(modifier = modifier.fillMaxWidth()) {
        ThemeTextField(
            value = value,
            onValueChange = onValueChange,
            label = label,
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { anchorHeightPx = it.size.height },
            trailingIcon = {
                ThemeIconButton(onClick = { expanded = true }) {
                    ThemeIcon(
                        imageVector = Icons.Filled.ExpandMore,
                        contentDescription = null,
                        tint = AnkioTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
        )
        // 与 Miuix 文档一致：WindowListPopup 需与 anchor 为同一 Box 的直接兄弟，无嵌套
        ThemeSuperListPopup(
            show = expanded,
            onDismissRequest = { expanded = false },
            offset = IntOffset(0, anchorHeightPx),
            maxHeight = 300.dp,
            minWidth = 200.dp,
            content = {
                ThemeListPopupColumn {
                    options.forEach { opt ->
                        ThemeListPopupItem(
                            text = opt,
                            onClick = {
                                onValueChange(opt)
                                expanded = false
                            }
                        )
                    }
                }
            }
        )
    }
}
