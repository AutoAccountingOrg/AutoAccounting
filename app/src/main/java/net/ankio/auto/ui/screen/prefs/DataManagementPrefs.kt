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

package net.ankio.auto.ui.screen.prefs

import android.content.Context
import androidx.core.net.toUri
import net.ankio.auto.R
import net.ankio.auto.http.RequestsUtils
import net.ankio.auto.utils.PrefManager

/** 数据管理设置 */
object DataManagementPrefs {

    const val MASK = "••••••••"

    interface Effects {
        fun backupLocal()
        fun restoreLocal()
        fun pickBackupFolder()
        fun backupWebdav()
        fun restoreWebdav()
        fun testExport()
        fun exportToggled()
        fun keepCountUpdated(count: Int)
        /** 导出测试进行中时禁用测试按钮 */
        val exportTesting: Boolean
    }

    fun store(): PrefStore = TablePrefStore(
        bools = mapOf(
            "auto_backup" to ({ PrefManager.autoBackup } to { v: Boolean -> PrefManager.autoBackup = v }),
            "setting_use_webdav" to ({ PrefManager.useWebdav } to { v: Boolean -> PrefManager.useWebdav = v }),
            "bill_export_enabled" to ({ PrefManager.billExportEnabled } to { v: Boolean -> PrefManager.billExportEnabled = v }),
        ),
        strs = mapOf(
            "bill_export_url" to ({ PrefManager.billExportUrl } to { v: String -> PrefManager.billExportUrl = v }),
            "bill_export_token" to ({ PrefManager.billExportToken } to { v: String -> PrefManager.billExportToken = v }),
            "setting_webdav_url" to ({ PrefManager.webdavUrl } to { v: String -> PrefManager.webdavUrl = v }),
            "setting_webdav_user" to ({ PrefManager.webdavUser } to { v: String -> PrefManager.webdavUser = v }),
            "setting_webdav_password" to ({ PrefManager.webdavPassword } to { v: String -> PrefManager.webdavPassword = v }),
            "localBackupPath" to ({ PrefManager.localBackupPath } to { v: String -> PrefManager.localBackupPath = v }),
        ),
        ints = mapOf(
            "setting_backup_keep_count" to ({ PrefManager.backupKeepCount } to { v: Int -> PrefManager.backupKeepCount = v }),
        ),
    )

    /** 保留份数：整数且限制在 1..100；非整数返回 null */
    fun parseKeepCount(text: String): Int? = text.trim().toIntOrNull()?.coerceIn(1, 100)

    fun isWebdavConfigured(store: PrefStore) =
        listOf("setting_webdav_url", "setting_webdav_user", "setting_webdav_password").all { store.str(it).isNotBlank() }

    /** WebDAV 列表失败时的提示文案（与旧实现一致） */
    fun webdavErrorMessage(ctx: Context, e: Throwable?): String = when {
        e is RequestsUtils.HttpException -> when (e.code) {
            401, 403 -> ctx.getString(R.string.webdav_error_auth, e.code)
            404 -> ctx.getString(R.string.webdav_error_path_not_found, e.code)
            else -> ctx.getString(R.string.webdav_error_list_failed, e.code, e.message ?: "")
        }
        e?.message?.contains("connect", true) == true || e?.message?.contains("timeout", true) == true ->
            ctx.getString(R.string.webdav_error_connect_restore)
        else -> ctx.getString(R.string.webdav_error_list_failed_simple, e?.message ?: ctx.getString(R.string.unknown_error))
    }

    fun controller(store: PrefStore, fx: Effects): PrefsController {
        val exportOn = { store.bool("bill_export_enabled") }
        val davOn = { store.bool("setting_use_webdav") }
        fun text(key: String, icon: Int, title: Int, emptySummary: Int, placeholder: String, password: Boolean, enabled: () -> Boolean) =
            TextPref(key, icon, title,
                summary = { ctx -> store.str(key).let { if (it.isEmpty()) ctx.getString(emptySummary) else if (password) MASK else it } },
                get = { store.str(key) }, set = { store.setStr(key, it); true },
                enabled = enabled, password = password, placeholder = placeholder)
        fun click(key: String, icon: Int, title: Int, summary: Int, action: () -> Unit, enabled: () -> Boolean = { true }) =
            ClickPref(key, icon, title, { it.getString(summary) }, action, enabled)

        return PrefsController(listOf(
            PrefSection(R.string.setting_bill_export_category, listOf(
                SwitchPref("bill_export_enabled", R.drawable.ic_sync, R.string.setting_bill_export_enabled, R.string.setting_bill_export_enabled_summary,
                    exportOn, { store.setBool("bill_export_enabled", it); fx.exportToggled() }),
                text("bill_export_url", R.drawable.ic_open_in_new, R.string.setting_bill_export_url, R.string.setting_bill_export_url_summary,
                    "https://example.invalid/autoaccounting/v1/bills", false, exportOn),
                text("bill_export_token", R.drawable.ic_lock, R.string.setting_bill_export_token, R.string.setting_bill_export_token_summary,
                    "Bearer token", true, exportOn),
                click("bill_export_test", R.drawable.ic_sync, R.string.setting_bill_export_test, R.string.setting_bill_export_test_summary,
                    fx::testExport, { exportOn() && !fx.exportTesting }),
            )),
            PrefSection(R.string.setting_category_auto_backup, listOf(
                SwitchPref("auto_backup", R.drawable.setting2_icon_backup, R.string.setting_auto_backup, R.string.setting_auto_backup_summary,
                    { store.bool("auto_backup") }, { store.setBool("auto_backup", it) }),
                TextPref("setting_backup_keep_count", R.drawable.setting2_icon_backup, R.string.setting_backup_keep_count,
                    summary = { ctx -> store.int("setting_backup_keep_count").let { ctx.resources.getQuantityString(R.plurals.setting_backup_keep_count_summary, it, it) } },
                    get = { store.int("setting_backup_keep_count").toString() },
                    set = { t -> parseKeepCount(t)?.let { store.setInt("setting_backup_keep_count", it); fx.keepCountUpdated(it); true } ?: false },
                    numeric = true),
            )),
            PrefSection(R.string.setting_category_local_backup, listOf(
                click("backupToLocal", R.drawable.setting2_icon_to_local, R.string.setting_backup_to_local, R.string.setting_backup_to_local_summary, fx::backupLocal),
                click("restoreFromLocal", R.drawable.setting2_icon_from_local, R.string.setting_restore_from_local, R.string.setting_restore_from_local_summary, fx::restoreLocal),
                ClickPref("setting_local_backup_path", R.drawable.setting2_icon_dir, R.string.setting_local_backup_path, { ctx ->
                    val p = store.str("localBackupPath")
                    if (p.isEmpty()) ctx.getString(R.string.setting_local_backup_path_summary) else p.toUri().lastPathSegment ?: p
                }, fx::pickBackupFolder),
            )),
            PrefSection(R.string.setting_category_webdav_backup, listOf(
                SwitchPref("setting_use_webdav", R.drawable.ic_sync, R.string.setting_use_webdav_replace_local, R.string.setting_use_webdav_replace_local_summary,
                    davOn, { store.setBool("setting_use_webdav", it) }),
                text("setting_webdav_url", R.drawable.ic_open_in_new, R.string.setting_webdav_url, R.string.setting_webdav_url_summary,
                    "https://dav.jianguoyun.com/dav/", false, davOn),
                text("setting_webdav_user", R.drawable.ic_explore, R.string.setting_webdav_user, R.string.setting_webdav_user_summary, "", false, davOn),
                text("setting_webdav_password", R.drawable.ic_lock, R.string.setting_webdav_password, R.string.setting_webdav_password_summary, "", true, davOn),
                click("backupToWebdav", R.drawable.setting2_icon_to_local, R.string.setting_backup_to_webdav, R.string.setting_backup_to_webdav_summary, fx::backupWebdav, davOn),
                click("restoreFromWebdav", R.drawable.setting2_icon_from_local, R.string.setting_restore_from_webdav, R.string.setting_restore_from_webdav_summary, fx::restoreWebdav, davOn),
            )),
        ))
    }
}
