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
import org.junit.Assert.assertTrue
import org.junit.Test

class SystemPrefsTest {
    private val log = mutableListOf<String>()
    private val fx = object : SystemPrefs.Effects {
        override fun applyLocale(tag: String) { log += "locale:$tag" }
        override fun applyNightMode(mode: Int) { log += "night:$mode" }
        override fun recreate() { log += "recreate" }
        override fun clearDatabase() { log += "clear" }
    }
    private val store = MapPrefStore(mutableMapOf("language" to "SYSTEM", "darkTheme" to "-1", "followSystemAccent" to true))
    private val c = SystemPrefs.controller(store, fx, languages = { listOf("System" to "SYSTEM", "English" to "en") })

    @Test fun languageAppliesOnlyOnChange() {
        val p = c.find("language") as ChoicePref
        c.choose(p, "SYSTEM")
        assertTrue(log.isEmpty())
        c.choose(p, "en")
        assertEquals(listOf("locale:en"), log)
    }

    @Test fun themeColorDependsOnSystemAccent() {
        val color = c.find("themeColor") as ChoicePref
        assertFalse(color.enabled())
        c.toggle(c.find("followSystemAccent") as SwitchPref, false)
        assertTrue(color.enabled())
        c.choose(color, "BLUE")
        assertEquals(listOf("recreate", "recreate"), log)
    }

    @Test fun nightModeAndClear() {
        val dark = c.find("darkTheme") as ChoicePref
        c.choose(dark, "-1")
        c.choose(dark, "2")
        c.click(c.find("clearDatabase"))
        assertEquals(listOf("night:2", "clear"), log)
    }
}
