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

package net.ankio.auto.storage.backup

import java.io.File

/**
 * 备份包中用户配置（shared_prefs）的读写，纯文件操作，不依赖 Context，便于单元测试。
 *
 * 备份包结构：
 * - 新版：data_dir/shared_prefs/...
 * - 旧版：根目录 settings.xml
 */
object PreferencesSnapshot {

    const val SNAPSHOT_PREFS_PATH = "data_dir/shared_prefs"
    const val LEGACY_SETTINGS_FILE = "settings.xml"

    enum class RestoreResult { Snapshot, Legacy, Nothing }

    /**
     * 把 [dataDir]/shared_prefs 复制到 [backupDir]/data_dir/shared_prefs
     * @return shared_prefs 不存在时返回 false
     */
    fun backup(dataDir: File, backupDir: File): Boolean {
        val prefsDir = File(dataDir, "shared_prefs")
        if (!prefsDir.exists()) return false
        prefsDir.copyRecursively(File(backupDir, SNAPSHOT_PREFS_PATH), overwrite = true)
        return true
    }

    /**
     * 从备份包恢复配置到 [dataDir]/shared_prefs，只覆盖同名文件，不删除其它运行时数据。
     * 没有 data_dir 快照时兼容旧版备份（仅 settings.xml）。
     */
    fun restore(backupDir: File, dataDir: File): RestoreResult {
        val targetPrefsDir = File(dataDir, "shared_prefs")
        val snapshotPrefsDir = File(backupDir, SNAPSHOT_PREFS_PATH)
        if (snapshotPrefsDir.exists()) {
            targetPrefsDir.mkdirs()
            snapshotPrefsDir.copyRecursively(targetPrefsDir, overwrite = true)
            return RestoreResult.Snapshot
        }

        val legacy = File(backupDir, LEGACY_SETTINGS_FILE)
        if (!legacy.exists()) return RestoreResult.Nothing
        targetPrefsDir.mkdirs()
        legacy.copyTo(File(targetPrefsDir, LEGACY_SETTINGS_FILE), overwrite = true)
        legacy.delete()
        return RestoreResult.Legacy
    }
}
