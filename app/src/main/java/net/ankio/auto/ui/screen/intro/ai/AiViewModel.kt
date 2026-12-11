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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.api.AiAPI
import net.ankio.auto.utils.PrefManager

/** 测试结果，UI 层负责本地化文案 */
sealed class AiTestResult {
    object NoConfig : AiTestResult()
    data class Success(val response: String) : AiTestResult()
    data class Failed(val error: String) : AiTestResult()
    /** 已连通，但回复未描述测试图片：模型不支持视觉 */
    data class VisionUnsupported(val response: String) : AiTestResult()
}

/** AI 设置页 ViewModel */
class AiViewModel : ViewModel() {

    var provider by mutableStateOf(PrefManager.apiProvider)
        private set
    var token by mutableStateOf(PrefManager.apiKey)
        private set
    var apiUri by mutableStateOf(PrefManager.apiUri)
        private set
    var model by mutableStateOf(PrefManager.apiModel)
        private set
    /** 本地 LLM 模型文件路径（provider 为「本地模型」时使用） */
    var localModelPath by mutableStateOf(PrefManager.localModelPath)
        private set

    var providerList by mutableStateOf<List<String>>(emptyList())
        private set
    var models by mutableStateOf<List<String>>(emptyList())
        private set
    var createKeyUri by mutableStateOf("")
        private set

    var tokenErrorResId by mutableStateOf<Int?>(null)
        private set
    var testResult by mutableStateOf<AiTestResult?>(null)
        private set
    var isLoading by mutableStateOf(false)
        private set

    init {
        refreshProviders()
    }

    fun updateProvider(value: String) {
        provider = value
        model = ""
        tokenErrorResId = null
        viewModelScope.launch { loadProviderInfo(value) }
    }

    fun updateToken(value: String) {
        token = value
        tokenErrorResId = null
    }

    fun updateApiUri(value: String) {
        apiUri = value
    }

    fun updateModel(value: String) {
        model = value
    }

    fun updateLocalModelPath(value: String) {
        localModelPath = value
    }

    private suspend fun loadProviderInfo(providerName: String) {
        runCatching { AiAPI.getInfo(providerName) }.onSuccess { info ->
            val r = resolveFormValues(savedConfig(), providerName, info)
            apiUri = r.apiUri
            model = r.model
            token = r.apiKey
            createKeyUri = info["createKeyUri"].orEmpty()
        }
    }

    fun refreshProvidersIfNeeded() {
        if (providerList.isNotEmpty() || isLoading) return
        refreshProviders()
    }

    fun refreshProviders() {
        viewModelScope.launch {
            isLoading = true
            try {
                val providers = AiAPI.getProviders()
                providerList = providers

                val selectedProvider = when {
                    provider.isNotBlank() && providers.contains(provider) -> provider
                    providers.isNotEmpty() -> providers.first()
                    else -> ""
                }

                if (provider != selectedProvider) {
                    provider = selectedProvider
                }

                if (selectedProvider.isNotEmpty()) {
                    loadProviderInfo(selectedProvider)
                }
            } finally {
                isLoading = false
            }
        }
    }

    fun fetchModels() {
        // 令牌可为空：本地 OpenAI 兼容服务无需密钥
        viewModelScope.launch {
            isLoading = true
            tokenErrorResId = null
            models = AiAPI.getModels(
                provider = provider,
                apiKey = token,
                apiUri = apiUri.takeIf { it.isNotEmpty() }
            )
            isLoading = false
        }
    }

    fun openGetTokenUrl() {
        if (createKeyUri.isNotEmpty()) {
            net.ankio.auto.utils.CustomTabsHelper.launchUrlOrCopy(createKeyUri)
        }
    }

    /** 测试文本能力：纯文本对话 */
    fun testTextAi() {
        performTest(
            userPrompt = "Hello, please respond with a simple greeting to confirm the connection is working.",
            image = null
        )
    }

    /** 测试视觉能力：发送小图，验证模型是否支持视觉 */
    fun testVisionAi() {
        // 32x32 纯红色 PNG：要求模型说出颜色，回复中包含"红/red"才算支持视觉
        performTest(
            userPrompt = VISION_TEST_PROMPT,
            image = VISION_TEST_IMAGE,
            validate = ::visionReplyMatches
        )
    }

    private fun performTest(userPrompt: String, image: String?, validate: ((String) -> Boolean)? = null) {
        if (!canTestAi(provider, model)) {
            testResult = AiTestResult.NoConfig
            return
        }
        viewModelScope.launch {
            isLoading = true
            testResult = null
            val result = AiAPI.request(
                systemPrompt = "You are a helpful assistant. Please respond briefly.",
                userPrompt = userPrompt,
                provider = provider,
                apiKey = token,
                apiUri = apiUri.takeIf { it.isNotEmpty() },
                model = model,
                image = image
            )
            isLoading = false
            if (result.isSuccess) {
                val response = result.getOrNull().orEmpty()
                val short = response.take(100) + if (response.length > 100) "..." else ""
                testResult = if (validate != null && !validate(response)) AiTestResult.VisionUnsupported(short)
                else AiTestResult.Success(short)
                // 注意：不能在 PrefManager.apply 内赋值，apiUri/token 会被解析为 PrefManager 自身字段
                persist(AiSavedConfig(provider, token, apiUri, model, localModelPath))
                PrefManager.featureAiAvailable = true
            } else {
                PrefManager.featureAiAvailable = false
                val errMsg = result.exceptionOrNull()?.message ?: "Empty response"
                testResult = AiTestResult.Failed(errMsg)
            }
        }
    }

    fun clearTestResult() {
        testResult = null
    }
}

private fun savedConfig() =
    AiSavedConfig(
        PrefManager.apiProvider,
        PrefManager.apiKey,
        PrefManager.apiUri,
        PrefManager.apiModel,
        PrefManager.localModelPath
    )

private fun persist(c: AiSavedConfig) {
    PrefManager.apiProvider = c.provider
    PrefManager.apiKey = c.apiKey
    PrefManager.apiUri = c.apiUri
    PrefManager.apiModel = c.model
    PrefManager.localModelPath = c.localModelPath
}

/** 已保存的 AI 配置 */
internal data class AiSavedConfig(
    val provider: String,
    val apiKey: String,
    val apiUri: String,
    val model: String,
    val localModelPath: String = "",
)

/**
 * 计算表单在选中 [providerName] 时应显示的值：
 * 与已保存的提供商相同 → 保留已保存的地址/令牌/模型（空值用提供商默认补齐）；
 * 切换到其他提供商 → 使用该提供商默认地址与模型，令牌清空。
 */
internal fun resolveFormValues(saved: AiSavedConfig, providerName: String, info: Map<String, String>): AiSavedConfig {
    val defUri = info["apiUri"].orEmpty()
    val defModel = info["apiModel"].orEmpty()
    return if (saved.provider == providerName) {
        saved.copy(apiUri = saved.apiUri.ifBlank { defUri }, model = saved.model.ifBlank { defModel })
    } else {
        AiSavedConfig(providerName, "", defUri, defModel, saved.localModelPath)
    }
}

/** 测试 AI 只要求提供商与模型；令牌可选（本地兼容服务无需密钥） */
internal fun canTestAi(provider: String, model: String): Boolean = provider.isNotBlank() && model.isNotBlank()

internal const val VISION_TEST_PROMPT =
    "What is the single solid color filling this image? Answer with one English color word only."
internal const val VISION_TEST_IMAGE =
    "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAACAAAAAgCAIAAAD8GO2jAAAAOklEQVR4nO3RQREAQAjDwHIa8C8PHSchfPhlBZSZUNOdS+90PR5Y8AfIRMhEyETIRMhEyETIRMhEIR9ZaAFOCBpzygAAAABJRU5ErkJggg=="

/** 视觉测试回复是否正确说出了测试图片的颜色（红色） */
internal fun visionReplyMatches(reply: String): Boolean {
    val r = reply.lowercase()
    if (Regex("(can't|cannot|unable|not able|don't have).{0,40}(see|view|image)").containsMatchIn(r)) return false
    return Regex("\\bred\\b").containsMatchIn(r) || reply.contains("红")
}
