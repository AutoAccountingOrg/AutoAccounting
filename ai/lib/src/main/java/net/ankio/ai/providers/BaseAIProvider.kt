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

package net.ankio.ai.providers

import net.ankio.ai.AiConfigSource
import okhttp3.OkHttpClient
import okhttp3.Request
import java.util.concurrent.TimeUnit

/**
 * AI 提供商的基础抽象类。
 *
 * - key/uri/model 不再直连宿主存储，统一经构造注入的 [AiConfigSource] 读取；
 * - [supportsVision] 标识模型是否支持视觉输入（本地小模型通常为 false）。
 */
abstract class BaseAIProvider(protected val source: AiConfigSource) {
    /**
     * 提供商名称，用于获取对应的API Key
     */
    abstract val name: String

    /**
     * URI for creating API key
     */
    abstract val createKeyUri: String

    /**
     * Get available models from the provider
     * @return List of available model names
     */
    abstract suspend fun getAvailableModels(): List<String>

    abstract val apiUri: String

    abstract var model: String

    /** 是否支持视觉输入（image 参数非空时以视觉模式调用）。 */
    open val supportsVision: Boolean = true

    suspend fun getApiKey(): String {
        return source.apiKey()
    }

    suspend fun getApiUri(): String {
        return source.apiUri(apiUri)
    }

    suspend fun getModel(): String {
        return source.apiModel(model)
    }

    /**
     * 发送请求到AI服务（返回 Result）。
     * @param image 可选，图片 Base64，非空时以视觉模式调用（需模型支持 vision）
     */
    abstract suspend fun request(
        system: String,
        user: String,
        image: String = "",
        onChunk: ((String) -> Unit)? = null
    ): Result<String>


    protected val client = OkHttpClient.Builder()
        .connectTimeout(5, TimeUnit.MINUTES)
        .writeTimeout(5, TimeUnit.MINUTES)
        .readTimeout(5, TimeUnit.MINUTES)
        .build()

    protected val gson = com.google.gson.Gson()

    fun String.removeThink(): String {
        // (?si) = DOTALL + IGNORECASE => “s” 让 . 匹配换行，“i” 忽略大小写
        val regex = Regex("(?si)<think\\b[^>]*?>.*?</think>")
        return replace(regex, "")          // 去掉所有 <think>…</think>
            .replace(Regex("\\n{3,}"), "\n\n") // 压缩连续空行
            .trim()
    }

    fun Request.Builder.addUserAgent() = apply {
        val version = net.ankio.ai.AiEnv.versionCode
        addHeader(
            "User-Agent",
            if (version > 0) "AutoAccounting/$version" else "AutoAccounting"
        )
    }
}
