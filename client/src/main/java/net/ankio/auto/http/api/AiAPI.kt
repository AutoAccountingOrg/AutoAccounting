package net.ankio.auto.http.api

import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.ankio.auto.http.LocalNetwork
import net.ankio.auto.http.ClientLogger as Logger
import org.ezbook.server.tools.runCatchingExceptCancel

object AiAPI {

    /**
     * 列出所有 AI 提供者名称（后端保留）
     */
    suspend fun getProviders(): List<String> = withContext(Dispatchers.IO) {

        return@withContext runCatchingExceptCancel {
            val resp = LocalNetwork.get<List<String>>("/ai/providers").getOrThrow()
            resp.data ?: emptyList()
        }.getOrElse {
            Logger.e("getProviders gson error: ${it.message}", it)
            emptyList()
        }
    }

    /**
     * 获取 Provider 信息（apiUri、apiModel）
     */
    suspend fun getInfo(provider: String): Map<String, String> = withContext(Dispatchers.IO) {

        return@withContext runCatchingExceptCancel {
            val resp =
                LocalNetwork.get<Map<String, String>>("/ai/info?provider=${provider}").getOrThrow()
            resp.data ?: emptyMap()
        }.getOrElse {
            Logger.e("getInfo error: ${it.message}", it)
            emptyMap()
        }
    }

    /**
     * 列出可用模型（POST），支持传入 provider 与 apiKey
     */
    suspend fun getModels(provider: String, apiKey: String, apiUri: String? = null): List<String> =
        withContext(Dispatchers.IO) {

            return@withContext runCatchingExceptCancel {
                val payload = mutableMapOf(
                    "provider" to provider,
                    "apiKey" to apiKey
                )
                apiUri?.takeIf { it.isNotEmpty() }?.let { payload["apiUri"] = it }
                val body = Gson().toJson(payload)
                val resp = LocalNetwork.post<List<String>>("/ai/models", body).getOrThrow()
                resp.data ?: emptyList()
            }.getOrElse {
                Logger.e("getModels error: ${it.message}", it)
                emptyList()
            }
        }

    /**
     * 向 AI 服务发送对话请求。
     * @param image 可选，图片 Base64（含 data:image/xxx;base64, 前缀），非空时以视觉模式调用
     */
    suspend fun request(
        systemPrompt: String,
        userPrompt: String,
        provider: String? = null,
        apiKey: String? = null,
        apiUri: String? = null,
        model: String? = null,
        image: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {

        return@withContext runCatchingExceptCancel {
            val payload = mutableMapOf<String, String>(
                "system" to systemPrompt,
                "user" to userPrompt
            )
            provider?.takeIf { it.isNotEmpty() }?.let { payload["provider"] = it }
            apiKey?.let { payload["apiKey"] = it }
            apiUri?.takeIf { it.isNotEmpty() }?.let { payload["apiUri"] = it }
            model?.takeIf { it.isNotEmpty() }?.let { payload["model"] = it }
            image?.takeIf { it.isNotEmpty() }?.let { payload["image"] = it }

            val body = Gson().toJson(payload)
            val resp = LocalNetwork.post<String>("/ai/request", body).getOrThrow()
            if (resp.code != 200) {
                throw Exception(resp.msg)
            }
            Result.success(resp.data ?: "")
        }.getOrElse {
            Logger.e("request error: ${it.message}", it)
            Result.failure(it)
        }
    }

    /**
     * 向 AI 服务发送流式对话请求
     * @param systemPrompt 系统提示词
     * @param userPrompt 用户输入
     * @param onChunk 接收到数据块时的回调函数
     * @param onComplete 请求完成时的回调函数
     * @param onError 发生错误时的回调函数
     */
    suspend fun requestStream(
        systemPrompt: String,
        userPrompt: String,
        onChunk: (String) -> Unit,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {},
        provider: String? = null,
        apiKey: String? = null,
        apiUri: String? = null,
        model: String? = null
    ) = withContext(Dispatchers.IO) {
        try {
            Logger.d("AI stream request started")
            val payload = mutableMapOf(
                "system" to systemPrompt,
                "user" to userPrompt
            )
            provider?.takeIf { it.isNotEmpty() }?.let { payload["provider"] = it }
            apiKey?.let { payload["apiKey"] = it }
            apiUri?.takeIf { it.isNotEmpty() }?.let { payload["apiUri"] = it }
            model?.takeIf { it.isNotEmpty() }?.let { payload["model"] = it }

            val body = Gson().toJson(payload)
            Logger.d("Request body: ${body.take(200)}...")

            LocalNetwork.postStream("/ai/request/stream", body) { event, data ->
                Logger.d("SSE event received: event=$event, data=${data.take(100)}...")
                when (event) {
                    "message" -> {
                        // 处理标准SSE消息
                        if (data == "[DONE]") {
                            Logger.d("AI stream request finished")
                            onComplete()
                        } else if (data.startsWith("{\"type\":\"connected\"}")) {
                            Logger.d("SSE connection established")
                        } else {
                            Logger.d("Data block received: ${data.take(50)}...")
                            onChunk(data)
                        }
                    }

                    "chunk" -> {
                        Logger.d("Chunk received: ${data.take(50)}...")
                        onChunk(data)
                    }

                    "done" -> {
                        Logger.d("AI stream request finished")
                        onComplete()
                    }

                    "error" -> {
                        Logger.e("AI stream request error: $data")
                        onError(data)
                    }

                    else -> {
                        Logger.d("Unknown event: event=$event, data=$data")
                    }
                }
            }
        } catch (e: Exception) {
            Logger.e("requestStream error: ${e.message}", e)
            onError(e.message ?: "Unknown error")
        }
    }
}
