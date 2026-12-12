/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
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

package net.ankio.auto.update

import android.content.Context
import androidx.core.net.toUri
import net.ankio.auto.BuildConfig
import net.ankio.auto.R
import net.ankio.auto.http.license.AppAPI
import net.ankio.auto.storage.CacheManager
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.dialog.UpdateDialog
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.CoroutineUtils.withIO
import net.ankio.auto.utils.CoroutineUtils.withMain
import net.ankio.auto.utils.CustomTabsHelper
import net.ankio.auto.utils.PrefManager

/**
 * 应用更新工具类：负责检查并展示应用升级信息。
 *
 * 设计目标：
 * 1. 保持调用方简单，仅需传递 [Context] 和是否来自用户触发的标记。
 * 2. UI 相关操作在主线程执行，网络与解析在 IO 线程执行。
 * 3. 按既有行为：
 *    - 用户触发：显示“检查更新”提示；无更新时提示“无需更新”。
 *    - 后台触发：静默检查，仅在有更新时弹出对话框。
 */
object AppUpdateHelper {

    /**
     * 是否允许自动检查更新（遵循用户设置）。
     */
    fun isAutoCheckEnabled(): Boolean = PrefManager.autoCheckAppUpdate

    /**
     * 解析 APK 下载地址。
     *
     * 优先使用 [UpdateModel.downloadUrl]（GitHub Release 地址，已镜像加速），
     * 旧缓存中没有该字段时回退云端路径。
     *
     * @param model 更新信息
     */
    fun apkUrl(model: UpdateModel): String =
        model.downloadUrl.ifEmpty { buildApkUrl(model.version) }

    /**
     * 构建 APK 下载链接（云端路径规范，作为无 downloadUrl 时的兜底）。
     * 云端目录使用首字母大写的渠道名（如 Stable）。
     *
     * @param version 云端返回的新版本号
     */
    private fun buildApkUrl(version: String): String {
        val channel = PrefManager.appChannel.replaceFirstChar { it.uppercase() }
        return "https://cloud.ankio.net/%E8%87%AA%E5%8A%A8%E8%AE%B0%E8%B4%A6/%E8%87%AA%E5%8A%A8%E8%AE%B0%E8%B4%A6/%E7%89%88%E6%9C%AC%E6%9B%B4%E6%96%B0/$channel/$version-release.apk"
    }

    /**
     * 检查是否有新版本可用（仅做网络请求与版本比较，不涉及 UI）。
     *
     * @return 有新版本时返回 [UpdateModel]，否则返回 null
     */
    suspend fun check(): UpdateModel? {
        val update = withIO {
            val json = AppAPI.lastVer()
            try {
                VersionUtils.fromJSON(json)
            } catch (_: NullPointerException) {
                val channel = PrefManager.appChannel
                CacheManager.remove("app_version_${channel}")
                null
            }
        } ?: return null
        return if (VersionUtils.isCloudVersionNewer(
                BuildConfig.VERSION_NAME,
                update.version
            )
        ) update else null
    }

    /**
     * 检查应用更新并根据结果向用户反馈。
     *
     * @param context 用于展示 UI 的上下文
     * @param fromUser 是否来自用户手动触发
     */
    suspend fun checkAndShow(context: Context, fromUser: Boolean) {
        if (fromUser) {
            withMain { ToastUtils.info(R.string.check_update) }
        }

        val update = withIO {
            val json = AppAPI.lastVer()
            try {
                VersionUtils.fromJSON(json)
            } catch (_: NullPointerException) {
                val channel = PrefManager.appChannel
                CacheManager.remove("app_version_${channel}")
                null
            }
        }

        if (update == null) {
            if (fromUser) {
                withMain { ToastUtils.error(R.string.no_need_to_update) }
            }
            return
        }

        if (!VersionUtils.isCloudVersionNewer(BuildConfig.VERSION_NAME, update.version)) {
            if (fromUser) {
                withMain { ToastUtils.error(R.string.no_need_to_update) }
            }
            return
        }

        withMain {
            BaseSheetDialog.create<UpdateDialog>(context)
                .setUpdateModel(update)
                .setRuleTitle(context.getString(R.string.app))
                .setOnClickUpdate {
                    CustomTabsHelper.launchUrl(apkUrl(update).toUri())
                }
                .show()
        }
    }
} 
