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

package net.ankio.ai.local

import android.content.Context
import com.google.mediapipe.tasks.genai.llminference.LlmInference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.ankio.ai.AiConfigSource
import net.ankio.ai.aiRunCatching
import net.ankio.ai.providers.BaseAIProvider
import java.io.File

/**
 * 本地 LLM 提供商：完全在设备上推理（MediaPipe / LiteRT 引擎，.litertlm 模型），
 * 无网络、无 API Key，适合作为在线 AI 的离线兜底与小模型（如 0.5B 级）实验入口。
 *
 * - 模型路径来自 [AiConfigSource.localModelPath]；为空时使用默认
 *   `filesDir/llm/model.litertlm`。
 * - 不支持视觉：image 参数被忽略（[supportsVision] 为 false）。
 * - 流式回调 [onChunk]：本地引擎一次成形，收到完整回复后回调一次。
 */
class LocalLlmProvider(source: AiConfigSource) : BaseAIProvider(source) {

    override val name: String = "local"

    override val createKeyUri: String = ""

    override val apiUri: String = ""

    override var model: String = DEFAULT_MODEL

    override val supportsVision: Boolean = false

    override suspend fun getAvailableModels(): List<String> = withContext(Dispatchers.IO) {
        val file = File(modelPath())
        if (file.exists() && file.length() > 0) listOf(file.name) else emptyList()
    }

    override suspend fun request(
        system: String,
        user: String,
        image: String,
        onChunk: ((String) -> Unit)?
    ): Result<String> = withContext(Dispatchers.IO) {
        aiRunCatching {
            val path = modelPath()
            val file = File(path)
            if (!file.exists()) {
                throw IllegalStateException("本地模型不存在: $path（可在 AI 设置中配置模型路径）")
            }
            val engine = obtainEngine(source.context, path)
            // MediaPipe 引擎无独立 system prompt 入口，直接拼接
            val prompt = if (system.isBlank()) user else "$system\n\n$user"
            val text = engine.generateResponse(prompt).removeThink()
            onChunk?.invoke(text)
            text
        }
    }

    private suspend fun modelPath(): String =
        source.localModelPath()
            .ifBlank { File(source.context.filesDir, "llm/model.litertlm").absolutePath }

    private companion object {
        const val DEFAULT_MODEL = "on-device"

        /** 引擎缓存：key = 模型路径。同路径复用，避免重复加载权重。 */
        private val engines = HashMap<String, LlmInference>()

        @Synchronized
        fun obtainEngine(context: Context, modelPath: String): LlmInference {
            engines[modelPath]?.let { return it }
            val options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelPath)
                .setMaxTokens(2048)
                .build()
            return LlmInference.createFromOptions(context, options)
                .also { engines[modelPath] = it }
        }
    }
}
