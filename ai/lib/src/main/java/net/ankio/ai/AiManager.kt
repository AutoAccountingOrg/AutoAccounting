/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-3.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.ankio.ai

import net.ankio.ai.local.LocalLlmProvider
import net.ankio.ai.providers.BaseAIProvider
import net.ankio.ai.providers.BigModelProvider
import net.ankio.ai.providers.ChatGPTProvider
import net.ankio.ai.providers.DeepSeekProvider
import net.ankio.ai.providers.GeminiProvider
import net.ankio.ai.providers.KimiProvider
import net.ankio.ai.providers.MiMoProvider
import net.ankio.ai.providers.OpenRouterProvider
import net.ankio.ai.providers.QWenProvider
import net.ankio.ai.providers.SiliconFlowProvider

/** 本地模型 provider 的展示名（AiManager 注册表与宿主 UI 共用）。 */
const val LOCAL_PROVIDER_NAME = "本地模型"


/**
 * AI 管理器：在线 LLM（OpenAI 兼容 / Gemini / 智谱等）与本地 LLM 的统一注册表。
 *
 * 配置（provider/key/uri/model/本地模型路径）经 [AiConfigSource] 由宿主注入，
 * 本模块不依赖任何具体存储实现。
 */
class AiManager(private val source: AiConfigSource) {

    /** 所有可用的 AI 提供者：展示名 → 构造工厂（含本地模型）。 */
    private val providers: Map<String, (AiConfigSource) -> BaseAIProvider> = linkedMapOf(
        "ChatGPT" to { ChatGPTProvider(it) },
        "DeepSeek" to { DeepSeekProvider(it) },
        "Gemini" to { GeminiProvider(it) },
        "Kimi" to { KimiProvider(it) },
        "智谱清言" to { BigModelProvider(it) },
        "OpenRouter" to { OpenRouterProvider(it) },
        "通义千问" to { QWenProvider(it) },
        "硅基流动" to { SiliconFlowProvider(it) },
        "小米MiMo" to { MiMoProvider(it) },
        LOCAL_PROVIDER_NAME to { LocalLlmProvider(it) },
    )

    /** 获取所有可用的AI提供者名称 */
    fun getProviderNames(): List<String> = providers.keys.toList()

    /** 获取指定名称的提供者；未知名称回退 DeepSeek。 */
    fun getProvider(providerName: String): BaseAIProvider {
        return (providers[providerName] ?: providers.getValue("DeepSeek"))(source)
    }

    /** 获取当前选择的AI提供者 */
    suspend fun getCurrentProvider(): BaseAIProvider {
        return getProvider(source.providerName())
    }

    suspend fun getAvailableModels(providerName: String): List<String> =
        getProvider(providerName).getAvailableModels()

    suspend fun getProviderInfo(providerName: String): HashMap<String, String> {
        val provider = getProvider(providerName)
        return hashMapOf(
            "apiUri" to provider.apiUri,
            "apiModel" to provider.model,
            "createKeyUri" to provider.createKeyUri,
        )
    }

    /**
     * 发送请求到AI服务
     * @param image 可选，图片 Base64 或 data:image/xxx;base64,xxx，非空时以视觉模式调用
     */
    suspend fun request(
        system: String,
        user: String,
        provider: BaseAIProvider? = null,
        image: String = ""
    ): Result<String> {
        return (provider ?: getCurrentProvider()).request(system, user, image, null)
    }

    /** 发送流式请求到当前AI服务；失败以异常上抛，避免前端只收到空的 [DONE]。 */
    suspend fun requestStream(
        system: String,
        user: String,
        provider: BaseAIProvider? = null,
        image: String = "",
        onChunk: (String) -> Unit
    ) {
        (provider ?: getCurrentProvider()).request(system, user, image, onChunk).getOrThrow()
    }
}
