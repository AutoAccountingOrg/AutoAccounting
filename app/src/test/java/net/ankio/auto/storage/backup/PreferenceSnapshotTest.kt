package net.ankio.auto.storage.backup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class PreferenceSnapshotTest {
    @get:Rule val temp = TemporaryFolder()

    @Test
    fun modernBackupKeepsXmlButRestoresMmkvWithoutResettingIt() {
        val root = temp.newFolder("backup")
        val source = temp.newFolder("source")
        val target = temp.newFolder("target")
        File(source, "settings.xml").writeText("legacy")
        val snapshot = PreferenceSnapshot(root)
        snapshot.backup(source) { dir ->
            assertEquals(File(root, "data_dir/files/mmkv"), dir)
            File(dir, "settings").writeText("current")
            File(dir, "settings.crc").writeText("crc")
        }
        var restored = false
        snapshot.restore(target, { dir ->
            assertEquals("current", File(dir, "settings").readText())
            assertEquals("crc", File(dir, "settings.crc").readText())
            restored = true
        }, { error("新版备份不能触发旧版迁移") })
        assertEquals(true, restored)
        assertEquals("legacy", File(target, "settings.xml").readText())
    }

    @Test
    fun mmkvOnlyDoesNotRequireSharedPreferences() {
        val root = temp.newFolder()
        val snapshot = PreferenceSnapshot(root)
        snapshot.backup(File(root, "missing")) { File(it, "settings").writeText("current") }
        var value: String? = null
        snapshot.restore(temp.newFolder(), { value = File(it, "settings").readText() }, { error("reset") })
        assertEquals("current", value)
    }

    @Test
    fun bothLegacyLayoutsResetOnlyAfterXmlIsInPlace() {
        for (path in listOf("data_dir/shared_prefs/settings.xml", "settings.xml")) {
            val root = temp.newFolder()
            val target = temp.newFolder()
            File(root, path).apply { parentFile!!.mkdirs() }.writeText("imported")
            File(target, "settings.xml").writeText("old")
            val stale = File(target, "settings.xml.bak")
            stale.writeText("old")
            var resets = 0
            PreferenceSnapshot(root).restore(target, { error("MMKV") }) {
                assertEquals("imported", File(target, "settings.xml").readText())
                assertFalse(stale.exists())
                resets++
            }
            assertEquals(1, resets)
        }
    }

    @Test
    fun unrelatedPreferencesDoNotEraseSettings() {
        val root = temp.newFolder()
        val other = File(root, "data_dir/shared_prefs/other.xml")
        other.parentFile!!.mkdirs()
        other.writeText("other")
        val target = temp.newFolder()
        PreferenceSnapshot(root).restore(target, { error("MMKV") }, { error("reset") })
        assertEquals("other", File(target, "other.xml").readText())
    }

    @Test
    fun failedXmlCopyDoesNotClearMmkv() {
        val root = temp.newFolder()
        File(root, "settings.xml").writeText("imported")
        val blocked = temp.newFile()
        assertThrows(IOException::class.java) {
            PreferenceSnapshot(root).restore(blocked, { error("MMKV") }, { error("reset") })
        }
    }

    @Test
    fun invalidMmkvIsRejectedEvenWhenLegacyXmlExists() {
        val root = temp.newFolder()
        File(root, "settings.xml").writeText("stale")
        File(root, "data_dir/files/mmkv").mkdirs()
        assertThrows(IllegalStateException::class.java) {
            PreferenceSnapshot(root).validate { error("invalid") }
        }
    }
}
