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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** 备份 / 恢复用户配置 */
class PreferencesSnapshotTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun File.write(path: String, text: String) =
        File(this, path).apply { parentFile?.mkdirs(); writeText(text) }

    @Test
    fun backup_copiesOnlySharedPrefs() {
        val dataDir = tmp.newFolder("data")
        dataDir.write("shared_prefs/settings.xml", "<map/>")
        dataDir.write("cache/big.bin", "x")
        val backupDir = tmp.newFolder("backup")

        assertTrue(PreferencesSnapshot.backup(dataDir, backupDir))
        assertEquals("<map/>", File(backupDir, "data_dir/shared_prefs/settings.xml").readText())
        assertFalse(File(backupDir, "data_dir/cache").exists())
    }

    @Test
    fun backup_withoutPrefsReturnsFalse() {
        assertFalse(PreferencesSnapshot.backup(tmp.newFolder("data"), tmp.newFolder("backup")))
    }

    @Test
    fun restore_snapshotOverwritesPrefsAndKeepsRuntimeData() {
        val backupDir = tmp.newFolder("backup")
        backupDir.write("data_dir/shared_prefs/settings.xml", "new")
        val dataDir = tmp.newFolder("data")
        dataDir.write("shared_prefs/settings.xml", "old")
        dataDir.write("shared_prefs/other.xml", "keep")
        dataDir.write("files/runtime.txt", "keep")

        assertEquals(PreferencesSnapshot.RestoreResult.Snapshot, PreferencesSnapshot.restore(backupDir, dataDir))
        assertEquals("new", File(dataDir, "shared_prefs/settings.xml").readText())
        assertEquals("keep", File(dataDir, "shared_prefs/other.xml").readText())
        assertEquals("keep", File(dataDir, "files/runtime.txt").readText())
    }

    @Test
    fun restore_legacyBackupRestoresSettingsXml() {
        val backupDir = tmp.newFolder("backup")
        backupDir.write("settings.xml", "legacy")
        val dataDir = tmp.newFolder("data")

        assertEquals(PreferencesSnapshot.RestoreResult.Legacy, PreferencesSnapshot.restore(backupDir, dataDir))
        assertEquals("legacy", File(dataDir, "shared_prefs/settings.xml").readText())
        assertFalse(File(backupDir, "settings.xml").exists())
    }

    @Test
    fun restore_emptyBackupDoesNothing() {
        val dataDir = tmp.newFolder("data")
        assertEquals(PreferencesSnapshot.RestoreResult.Nothing, PreferencesSnapshot.restore(tmp.newFolder("backup"), dataDir))
        assertFalse(File(dataDir, "shared_prefs").exists())
    }

    @Test
    fun backupThenRestore_roundTrip() {
        val src = tmp.newFolder("src")
        src.write("shared_prefs/settings.xml", "<map><string name=\"k\">v</string></map>")
        val backupDir = tmp.newFolder("backup")
        PreferencesSnapshot.backup(src, backupDir)

        val dst = tmp.newFolder("dst")
        PreferencesSnapshot.restore(backupDir, dst)
        assertEquals(
            File(src, "shared_prefs/settings.xml").readText(),
            File(dst, "shared_prefs/settings.xml").readText()
        )
    }
}
