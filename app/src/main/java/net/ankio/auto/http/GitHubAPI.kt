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

package net.ankio.auto.http

import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import net.ankio.auto.storage.Logger
import org.ezbook.server.tools.runCatchingExceptCancel

/**
 * GitHub 加速接口（https://api.ankio.net/gh）。
 *
 * 提供两类能力：
 * - Release API 代理：透传 GitHub API 响应，仅 200 响应缓存 30 分钟
 * - 镜像加速：把 github.com 地址封装成延迟最低的镜像地址，加速安装包下载
 */
object GitHubAPI {

    private const val BASE_URL = "https://api.ankio.net"

    private val client by lazy { RequestsUtils() }

    /**
     * Release 列表（按发布时间倒序）。
     *
     * @param perPage 每页数量
     */
    suspend fun releases(owner: String, repo: String, perPage: Int = 30): JsonArray? =
        runCatchingExceptCancel {
            val result = client.get(
                "$BASE_URL/gh/repos/$owner/$repo/releases",
                hashMapOf("per_page" to perPage.toString())
            ).getOrThrow()
            Gson().fromJson(result, JsonArray::class.java)
        }.getOrElse {
            Logger.e("releases error: ${it.message}", it)
            null
        }

    /**
     * 最新非预发布 Release（GitHub `latest` 语义）。
     */
    suspend fun latestRelease(owner: String, repo: String): JsonObject? =
        runCatchingExceptCancel {
            val result = client.get("$BASE_URL/gh/repos/$owner/$repo/releases/latest").getOrThrow()
            Gson().fromJson(result, JsonObject::class.java)
        }.getOrElse {
            Logger.e("latestRelease error: ${it.message}", it)
            null
        }

    /**
     * 封装加速地址：返回延迟最低的镜像，取不到时回退原始 github.com 地址。
     *
     * @param githubUrl github.com 完整地址（如 Release 资源下载地址）
     */
    suspend fun mirrorUrl(githubUrl: String): String =
        runCatchingExceptCancel {
            val result = client.get(
                "$BASE_URL/gh/mirrors",
                hashMapOf("url" to githubUrl)
            ).getOrThrow()
            val json = Gson().fromJson(result, JsonObject::class.java)
            val data = json?.getAsJsonObject("data")
            val mirrors = data?.getAsJsonArray("mirrors")
            mirrors?.firstOrNull()?.asString ?: githubUrl
        }.getOrElse {
            Logger.e("mirrorUrl error: ${it.message}", it)
            githubUrl
        }
}
