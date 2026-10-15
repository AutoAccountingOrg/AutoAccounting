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

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DataManagementPrefsTest {
    private val log = mutableListOf<String>()
    private var testing = false
    private val fx = object : DataManagementPrefs.Effects {
        override fun backupLocal() { log += "backupLocal" }
        override fun restoreLocal() { log += "restoreLocal" }
        override fun pickBackupFolder() { log += "folder" }
        override fun backupWebdav() { log += "backupDav" }
        override fun restoreWebdav() { log += "restoreDav" }
        override fun testExport() { log += "test" }
        override fun exportToggled() { log += "toggled" }
        override fun keepCountUpdated(count: Int) { log += "keep:$count" }
        override val exportTesting get() = testing
    }
    private val store = MapPrefStore(mutableMapOf("setting_backup_keep_count" to 10))
    private val c = DataManagementPrefs.controller(store, fx)

    @Test fun keepCountClampsAndRejectsGarbage() {
        assertEquals(100, DataManagementPrefs.parseKeepCount("500"))
        assertEquals(1, DataManagementPrefs.parseKeepCount("0"))
        assertNull(DataManagementPrefs.parseKeepCount("x"))
        val p = c.find("setting_backup_keep_count") as TextPref
        c.click(p); c.submitEdit("abc")
        assertNotNull(c.editing)
        c.submitEdit("200")
        assertEquals(100, store.int("setting_backup_keep_count"))
        assertEquals(listOf("keep:100"), log)
    }

    @Test fun exportSectionGatedAndTestDisabledWhileRunning() {
        val test = c.find("bill_export_test")
        assertFalse(test.enabled())
        c.toggle(c.find("bill_export_enabled") as SwitchPref, true)
        assertEquals(listOf("toggled"), log)
        assertTrue(test.enabled())
        testing = true
        assertFalse(test.enabled())
    }

    @Test fun webdavGatingAndConfigured() {
        c.click(c.find("backupToWebdav"))
        assertTrue(log.isEmpty())
        store.setBool("setting_use_webdav", true)
        c.click(c.find("backupToWebdav"))
        assertEquals(listOf("backupDav"), log)
        assertFalse(DataManagementPrefs.isWebdavConfigured(store))
        listOf("setting_webdav_url", "setting_webdav_user", "setting_webdav_password").forEach { store.setStr(it, "x") }
        assertTrue(DataManagementPrefs.isWebdavConfigured(store))
    }

    @Test fun passwordMasked() {
        val p = c.find("setting_webdav_password") as TextPref
        assertTrue(p.password)
    }
}
