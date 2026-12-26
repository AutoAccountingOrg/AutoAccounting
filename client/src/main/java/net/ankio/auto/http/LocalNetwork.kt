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

package net.ankio.auto.http

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.ankio.auto.http.ClientLogger as Logger
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.ezbook.server.models.ResultModel
import org.ezbook.server.tools.runCatchingExceptCancel
import java.net.Proxy
import java.util.concurrent.TimeUnit

object LocalNetwork {
    // 1. 复用同一个 OkHttpClient，按需配置超时 & 禁用代理
    val client by lazy {
        RequestsUtils()
    }

    /** 本地服务地址；仅测试会替换为随机端口的内嵌服务 */
    @Volatile
    var baseUrl = "http://127.0.0.1:52045"


    /**
     * 发起 POST 请求，返回 Result<String>
     * - payload 为 JsonObject 时使用 JSON 请求，否则按字符串发送
     */
    suspend inline fun <reified T> post(
        path: String,
        payload: Any? = null,
    ): Result<ResultModel<T>> = withContext(Dispatchers.IO) {
        val url = "${baseUrl}/${path.trimStart('/')}"
        client.noProxy().addHeader("Authorize", "")
        val data = when (payload) {
            is JsonObject -> client.json(url, payload)
            else -> client.jsonStr(url, payload.toString())
        }
        data.map { json ->
            val type = object : TypeToken<ResultModel<T>>() {}.type
            Gson().fromJson(json, type)
        }
    }

    /**
     * 判断本地服务是否联通。
     * 发起 GET / 请求，成功返回 true，失败（连接超时、连接拒绝等）返回 false。
     */
    suspend fun isReachable(): Boolean = withContext(Dispatchers.IO) {
        get<String>("").isSuccess
    }

    /**
     * 发起 GET 请求，返回 Result<String>
     */
    suspend inline fun <reified T> get(
        path: String,
    ): Result<ResultModel<T>> = withContext(Dispatchers.IO) {
        val url = "${baseUrl}/${path.trimStart('/')}"
        client.noProxy().addHeader("Authorize", "")
        val data = client.get(url)
        data.map { json ->
            val type = object : TypeToken<ResultModel<T>>() {}.type
            Gson().fromJson<ResultModel<T>>(json, type)
        }
    }

    /**
     * 通用请求方法 - 根据是否有payload自动选择GET或POST
     *
     * @param path        请求路径（自动拼接到 http://127.0.0.1:52045/）
     * @param payload     可选请求体，为空则使用GET请求，否则使用POST请求
     */
    /**
     * 通用请求：payload 为空则 GET，否则 POST。
     */
    suspend inline fun <reified T> request(
        path: String,
        payload: String? = null,
    ): Result<ResultModel<T>> = withContext(Dispatchers.IO) {
        if (payload.isNullOrEmpty()) get<T>(path) else post<T>(path, payload)
    }

    /**
     * 发起流式POST请求
     * @param path 请求路径
     * @param payload 请求体
     * @param onEvent 事件回调函数，参数为(event, data)
     */
    suspend fun postStream(
        path: String,
        payload: String,
        onEvent: (String, String) -> Unit
    ) = withContext(Dispatchers.IO) {
        val url = "${baseUrl}/${path.trimStart('/')}"

        // 创建专用的OkHttpClient用于流式请求
        val streamClient = OkHttpClient.Builder()
            .readTimeout(5, TimeUnit.MINUTES)
            .connectTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .proxy(Proxy.NO_PROXY)
            .build()

        val request = Request.Builder()
            .url(url)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "text/event-stream")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        runCatchingExceptCancel {
            streamClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Logger.e("Stream request failed: code=${response.code}")
                    onEvent("error", "HTTP ${response.code}")
                    return@withContext
                }


                Logger.d("Stream request succeeded, start reading")
                val source = response.body?.source()
                if (source == null) {
                    Logger.e("Response body is empty")
                    onEvent("error", "Empty response body")
                    return@withContext
                }

                runCatchingExceptCancel {
                    var lineCount = 0
                    while (!source.exhausted()) {
                        val line = source.readUtf8Line() ?: break
                        lineCount++

                        if (line.trim().isEmpty()) {
                            continue // 跳过空行
                        }

                        Logger.d("Read line ${lineCount}: $line")

                        // 处理SSE格式的数据
                        when {
                            line.startsWith("data: ") -> {
                                val data = line.substring(6) // 移除"data: "前缀
                                Logger.d("Handle data: ${data.take(100)}...")

                                if (data == "[DONE]") {
                                    Logger.d("Done signal received")
                                    break
                                } else if (data == "[START]") {
                                    Logger.d("SSE connection established")
                                } else {
                                    onEvent("message", data)
                                }
                            }

                            line.startsWith("event: ") -> {
                                val eventType = line.substring(7) // 移除"event: "前缀
                                Logger.d("Event type: $eventType")
                            }

                            line.startsWith("id: ") -> {
                                val id = line.substring(4) // 移除"id: "前缀
                                Logger.d("Event id: $id")
                            }

                            else -> {
                                Logger.d("Unknown SSE line: $line")
                            }
                        }
                    }
                    Logger.d("Stream finished: lines=${lineCount}")
                }.onFailure {
                    Logger.e("Failed to read stream: ${it.message}", it)
                    onEvent("error", it.message ?: "Unknown error")
                }
            }
        }.onFailure {
            Logger.e("Failed to create stream request: ${it.message}", it)
            onEvent("error", it.message ?: "Unknown error")
        }
    }
}
