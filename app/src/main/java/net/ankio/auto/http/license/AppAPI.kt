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
 *   limitations under the License.
 */

package net.ankio.auto.http.license

import com.google.gson.JsonElement
import com.google.gson.JsonObject
import net.ankio.auto.http.GitHubAPI
import net.ankio.auto.utils.DateUtils
import net.ankio.auto.utils.PrefManager
import org.markdownj.MarkdownProcessor
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * 应用更新 API。
 *
 * 数据源为 GitHub Release（经 [GitHubAPI] 代理并缓存），
 * 按 [PrefManager.appChannel] 渠道挑选对应的 Release。
 */
object AppAPI {

    /** 应用仓库 */
    private const val OWNER = "AutoAccountingOrg"
    private const val REPO = "AutoAccounting"

    /**
     * 获取当前渠道的最新版本信息（带30分钟缓存）
     *
     * 缓存策略：
     * - 缓存键基于当前更新渠道生成，不同渠道独立缓存
     * - 缓存30分钟，避免频繁请求服务器
     * - 网络请求失败时仍返回缓存数据（如果存在）
     *
     * 返回的 JSON 形如 `{version, date, log, downloadUrl}`，由 [net.ankio.auto.update.VersionUtils.fromJSON] 解析。
     *
     * @param forceRefresh 是否强制刷新缓存（用于强制更新场景）
     */
    suspend fun lastVer(forceRefresh: Boolean = false): JsonObject? {
        val channel = PrefManager.appChannel
        val cacheKey = "app_version_$channel"

        return VersionCacheHelper.getCachedVersion(cacheKey, forceRefresh) {
            val release = releaseForChannel(channel)
            if (release == null) "" else buildUpdateJson(release)
        }
    }

    /**
     * 按渠道挑选 Release。
     *
     * Release 标签形如 `4.0.1-Stable.20260216_0950`，渠道即标签中的渠道段：
     * - [PrefManager.CHANNEL_PREVIEW]：取最新一条 `-Canary.` 标签的 Release
     * - 其余（[PrefManager.CHANNEL_STABLE]）：GitHub `latest` 语义，即最新非预发布
     *
     * 找不到匹配项时回退到 `latest`，避免渠道切换后无更新可查。
     */
    private suspend fun releaseForChannel(channel: String): JsonObject? {
        val tagChannel = if (channel == PrefManager.CHANNEL_PREVIEW) "Canary" else "Stable"
        val matched = GitHubAPI.releases(OWNER, REPO)?.firstOrNull {
            it.asJsonObject.getAsString("tag_name").contains("-$tagChannel.")
        }
        return matched?.asJsonObject ?: GitHubAPI.latestRelease(OWNER, REPO)
    }

    /**
     * 把 GitHub Release 映射成更新对话框所需的结构。
     *
     * - `log`：Release body 是 Markdown，转成 HTML 供 UpdateDialog 渲染
     * - `date`：`published_at`（UTC）格式化为本地时间
     * - `downloadUrl`：APK 资源地址，经镜像加速封装后下载更快
     */
    private suspend fun buildUpdateJson(release: JsonObject): String {
        val assets = release.getAsJsonArray("assets")
        val apk = assets?.firstOrNull { it.asJsonObject.getAsString("name").endsWith(".apk") }
            ?.asJsonObject
        val githubUrl = apk?.getAsString("browser_download_url")

        return JsonObject().apply {
            addProperty("version", release.getAsString("tag_name"))
            addProperty("date", formatDate(release.getAsString("published_at")))
            addProperty("log", MarkdownProcessor().markdown(release.getAsString("body")))
            addProperty(
                "downloadUrl",
                if (githubUrl.isNullOrEmpty()) "" else GitHubAPI.mirrorUrl(githubUrl)
            )
        }.toString()
    }

    /**
     * 格式化 GitHub 的 `published_at`（形如 `2026-02-16T01:54:18Z`）为本地时间字符串。
     */
    private fun formatDate(publishedAt: String): String {
        if (publishedAt.isEmpty()) return ""
        return runCatching {
            val parser = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            parser.timeZone = TimeZone.getTimeZone("UTC")
            DateUtils.stampToDate(parser.parse(publishedAt)?.time ?: System.currentTimeMillis())
        }.getOrElse { publishedAt }
    }

    /** 安全读取字符串字段，缺失时返回空串 */
    private fun JsonObject.getAsString(key: String): String = get(key)?.asString ?: ""

    /** 安全读取字符串字段，缺失时返回空串 */
    private fun JsonElement.getAsString(key: String): String =
        (this as? JsonObject)?.get(key)?.asString ?: ""
}
