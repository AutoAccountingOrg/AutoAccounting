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

package org.ezbook.server.ai

import android.content.Context
import net.ankio.ai.AiConfigSource
import net.ankio.ai.AiEnv
import net.ankio.ai.LOCAL_PROVIDER_NAME
import net.ankio.ai.providers.BaseAIProvider
import org.ezbook.server.Server
import org.ezbook.server.tools.SettingUtils

/** 本地模型 provider 展示名（转发 :ai 模块常量，供宿主 UI 复用）。 */
const val LOCAL_PROVIDER_NAME = net.ankio.ai.LOCAL_PROVIDER_NAME

/**
 * AI 管理器（server 门面）。
 *
 * Provider 注册表与在线/本地请求逻辑已拆至 [:ai](https://github.com/AnkioTomas/ai)
 * 子模块（[net.ankio.ai.AiManager]）；这里保留同名单例与旧 API，
 * 把 [SettingUtils] 的设置存储适配为 [AiConfigSource] 注入。
 */
class AiManager {

    private val delegate = net.ankio.ai.AiManager(SettingAiConfigSource)

    /** 获取所有可用的AI提供者名称 */
    fun getProviderNames(): List<String> = delegate.getProviderNames()

    /** 获取指定名称的AI提供者实例 */
    fun getProvider(providerName: String): BaseAIProvider = delegate.getProvider(providerName)

    suspend fun getAvailableModels(providerName: String): List<String> =
        delegate.getAvailableModels(providerName)

    suspend fun getProviderInfo(providerName: String): HashMap<String, String> =
        delegate.getProviderInfo(providerName)

    /**
     * 发送请求到AI服务
     * @param image 可选，图片 Base64 或 data:image/xxx;base64,xxx，非空时以视觉模式调用
     */
    suspend fun request(
        system: String,
        user: String,
        provider: BaseAIProvider? = null,
        image: String = ""
    ): Result<String> = delegate.request(system, user, provider, image)

    /** 发送流式请求到当前AI服务 */
    suspend fun requestStream(
        system: String,
        user: String,
        provider: BaseAIProvider? = null,
        image: String = "",
        onChunk: (String) -> Unit
    ) = delegate.requestStream(system, user, provider, image, onChunk)

    companion object {
        @Volatile
        private var instance: AiManager? = null

        /** 获取AiManager单例实例 */
        fun getInstance(): AiManager {
            return instance ?: synchronized(this) {
                instance ?: AiManager().also {
                    // 供 provider 的 User-Agent 使用
                    AiEnv.versionCode = Server.versionCode
                    it
                }
            }
        }
    }
}

/** [AiConfigSource] 的 SettingUtils 实现：把 server 的设置存储映射给 :ai 模块。 */
private object SettingAiConfigSource : AiConfigSource {
    override suspend fun providerName(): String = SettingUtils.apiProvider()
    override suspend fun apiKey(): String = SettingUtils.apiKey("")
    override suspend fun apiUri(fallback: String): String = SettingUtils.apiUri(fallback)
    override suspend fun apiModel(fallback: String): String = SettingUtils.apiModel(fallback)
    override suspend fun localModelPath(): String = SettingUtils.aiLocalModelPath()
    override val context: Context get() = Server.application
}
