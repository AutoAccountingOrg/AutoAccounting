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
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.auto.ui.screen.common.RowDivider
import net.ankio.auto.ui.screen.common.DesignCard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.background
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import org.ezbook.server.ai.LOCAL_PROVIDER_NAME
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
        localModelPath = vm.localModelPath,
        onLocalModelPathChange = { vm.updateLocalModelPath(it) },
        onProviderDropdownOpen = { vm.refreshProvidersIfNeeded() },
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
    localModelPath: String = "",
    onLocalModelPathChange: (String) -> Unit = {},
    onProviderDropdownOpen: () -> Unit,
    onFetchModels: () -> Unit,
    onTestTextAi: () -> Unit,
    onTestVisionAi: () -> Unit,
    onOpenGetTokenUrl: () -> Unit,
) {
    val d = AnkioTheme.design
    // 设计稿：标签/取值分组行（一张卡片），下方测试按钮与结果块；不在此处滚动，由父级处理
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        DesignCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(horizontal = d.dimens.cardPadding)) {
                FormRow(stringResource(R.string.ai_provider_hint), AiFormTags.PROVIDER) {
                    PopupValue(provider, providerList, onProviderChange, onProviderDropdownOpen,
                        emptyText = stringResource(R.string.ai_provider_empty))
                }
                RowDivider(0.dp)
                // 本地模型：展示模型文件路径输入（默认 filesDir/llm/model.litertlm）
                if (provider == LOCAL_PROVIDER_NAME) {
                    FormRow(stringResource(R.string.ai_local_model_path), AiFormTags.LOCAL_MODEL) {
                        InlineField(localModelPath, onLocalModelPathChange, "llm/model.litertlm",
                            modifier = Modifier.weight(1f))
                    }
                    RowDivider(0.dp)
                }
                FormRow(stringResource(R.string.setting_bill_one_api_uri), AiFormTags.URI) {
                    InlineField(apiUri, onApiUriChange, "https://", keyboard = KeyboardType.Uri)
                }
                RowDivider(0.dp)
                FormRow(stringResource(R.string.ai_token_hint), AiFormTags.TOKEN) {
                    InlineField(token, onTokenChange, "sk-…", keyboard = KeyboardType.Password,
                        password = !BuildConfig.DEBUG, modifier = Modifier.weight(1f))
                    ThemeIconButton(onClick = onOpenGetTokenUrl, modifier = Modifier.size(32.dp)) {
                        ThemeIcon(Icons.AutoMirrored.Filled.OpenInNew, stringResource(R.string.ai_get_token),
                            Modifier.size(18.dp), tint = d.colors.accent)
                    }
                }
                if (tokenErrorResId != null) {
                    ThemeText(stringResource(tokenErrorResId), d.type.caption, d.colors.danger,
                        Modifier.fillMaxWidth().padding(bottom = 6.dp))
                }
                RowDivider(0.dp)
                FormRow(stringResource(R.string.ai_model_hint), AiFormTags.MODEL) {
                    InlineField(model, onModelChange, "model", modifier = Modifier.weight(1f))
                    PopupValue(null, models, onModelChange, {}, emptyText = "")
                    ThemeIconButton(onClick = onFetchModels, modifier = Modifier.size(32.dp)) {
                        ThemeIcon(Icons.Filled.Refresh, null, Modifier.size(18.dp), tint = d.colors.accent)
                    }
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeSecondaryButton(onClick = onTestTextAi, text = stringResource(R.string.ai_test_text), modifier = Modifier.weight(1f))
            ThemePrimaryButton(onClick = onTestVisionAi, text = stringResource(R.string.ai_test_vision), modifier = Modifier.weight(1f))
        }

        AnimatedVisibility(visible = testResult != null) {
            val ok = testResult is AiTestResult.Success
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                    .background(if (ok) d.colors.successSoft else d.colors.dangerSoft).padding(14.dp)
                    .testTag(AiFormTags.RESULT),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ThemeText(stringResource(R.string.ai_test_result), d.type.rowTitle, if (ok) d.colors.success else d.colors.danger)
                ThemeText(
                    text = when (val r = testResult) {
                        is AiTestResult.NoConfig -> stringResource(R.string.ai_test_no_config)
                        is AiTestResult.Success -> stringResource(R.string.ai_test_success_message) + "\n\n" + r.response
                        is AiTestResult.Failed -> stringResource(R.string.ai_test_failed_message, r.error)
                        is AiTestResult.VisionUnsupported -> stringResource(R.string.ai_test_vision_unsupported, r.response)
                        null -> ""
                    },
                    style = d.type.rowSub, color = d.colors.text,
                )
            }
        }
    }
}

object AiFormTags {
    const val PROVIDER = "ai_form_provider"
    const val LOCAL_MODEL = "ai_form_local_model"
    const val URI = "ai_form_uri"
    const val TOKEN = "ai_form_token"
    const val MODEL = "ai_form_model"
    const val RESULT = "ai_form_result"
}

/** 标签在左（固定宽）、取值在右的表单行 */
@Composable
private fun FormRow(label: String, tag: String, content: @Composable RowScope.() -> Unit) {
    val d = AnkioTheme.design
    Row(Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(tag), verticalAlignment = Alignment.CenterVertically) {
        ThemeText(label, d.type.body, d.colors.muted, Modifier.width(84.dp), maxLines = 1)
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically, content = content)
    }
}

/** 无边框、右对齐的行内输入框 */
@Composable
private fun InlineField(
    value: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboard: KeyboardType = KeyboardType.Text,
    password: Boolean = false,
) {
    val d = AnkioTheme.design
    val style = d.type.body.copy(color = d.colors.text, textAlign = TextAlign.End)
    BasicTextField(
        value = value, onValueChange = onChange, singleLine = true, textStyle = style,
        cursorBrush = SolidColor(d.colors.accent),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        modifier = modifier.padding(vertical = 12.dp),
        decorationBox = { inner ->
            Box(contentAlignment = Alignment.CenterEnd) {
                if (value.isEmpty()) ThemeText(placeholder, style, d.colors.muted)
                inner()
            }
        },
    )
}

/** 取值 + 下拉箭头，点击弹出列表；value 为 null 时只显示箭头 */
@Composable
private fun PopupValue(
    value: String?,
    options: List<String>,
    onValueChange: (String) -> Unit,
    onExpandRequest: () -> Unit,
    emptyText: String,
) {
    val d = AnkioTheme.design
    var expanded by remember { mutableStateOf(false) }
    var anchorHeightPx by remember { mutableStateOf(0) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp)).clickable { onExpandRequest(); expanded = true }
                .padding(vertical = 10.dp, horizontal = 4.dp)
                .onGloballyPositioned { anchorHeightPx = it.size.height },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (value != null) ThemeText(value, d.type.body, d.colors.text, maxLines = 1)
            ThemeIcon(Icons.Filled.ExpandMore, null, Modifier.size(20.dp), tint = d.colors.muted)
        }
        ThemeSuperListPopup(
            show = expanded,
            onDismissRequest = { expanded = false },
            offset = IntOffset(0, anchorHeightPx),
            maxHeight = 300.dp,
            minWidth = 200.dp,
            content = {
                ThemeListPopupColumn {
                    if (options.isEmpty() && emptyText.isNotEmpty()) ThemeListPopupItem(text = emptyText, onClick = {})
                    options.forEach { opt ->
                        ThemeListPopupItem(text = opt, onClick = { onValueChange(opt); expanded = false })
                    }
                }
            },
        )
    }
}
