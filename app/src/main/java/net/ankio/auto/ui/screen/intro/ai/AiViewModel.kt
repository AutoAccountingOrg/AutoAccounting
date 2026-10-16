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

    private suspend fun loadProviderInfo(providerName: String) {
        runCatching { AiAPI.getInfo(providerName) }.onSuccess { info ->
            apiUri = info["apiUri"].orEmpty()
            model = info["apiModel"].orEmpty()
            createKeyUri = info["createKeyUri"].orEmpty()
            token = ""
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
        // 1x1 透明 PNG，用于测试视觉 API 是否可用
        val testImage =
            "data:image/png;base64,iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8BQDwAEhQGAhKmMIQAAAABJRU5ErkJggg=="
        performTest(
            userPrompt = "What do you see in this image? Reply briefly.",
            image = testImage
        )
    }

    private fun performTest(userPrompt: String, image: String?) {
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
                testResult =
                    AiTestResult.Success(response.take(100) + if (response.length > 100) "..." else "")
                PrefManager.apply {
                    apiProvider = provider
                    apiKey = token
                    this.apiUri = apiUri
                    apiModel = model
                    featureAiAvailable = true
                }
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

/** 测试 AI 只要求提供商与模型；令牌可选（本地兼容服务无需密钥） */
internal fun canTestAi(provider: String, model: String): Boolean = provider.isNotBlank() && model.isNotBlank()
