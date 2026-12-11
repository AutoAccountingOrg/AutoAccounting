/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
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

import android.content.Context

/**
 * AI 配置来源抽象：宿主（如 :server）把自己的设置存储映射到这里，
 * :ai 模块不感知具体存储实现（MMKV / DataStore / SharedPreferences）。
 */
interface AiConfigSource {
    /** 当前选中的 provider 名称（[AiManager.getProviderNames] 中的键）。 */
    suspend fun providerName(): String

    /** API Key；本地 OpenAI 兼容服务可为空。 */
    suspend fun apiKey(): String

    /**
     * API 地址。[fallback] 为 provider 默认地址：
     * 设置值非空时优先使用设置值。
     */
    suspend fun apiUri(fallback: String): String

    /** API 模型。[fallback] 为 provider 默认模型，语义同 [apiUri]。 */
    suspend fun apiModel(fallback: String): String

    /** 本地 LLM 模型文件路径（.litertlm）；空字符串表示未配置。 */
    suspend fun localModelPath(): String

    /** Android 上下文，本地 LLM 引擎初始化需要。 */
    val context: Context
}
