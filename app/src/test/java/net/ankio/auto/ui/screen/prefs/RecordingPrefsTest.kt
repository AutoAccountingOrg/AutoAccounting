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
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordingPrefsTest {
    private val log = mutableListOf<String>()
    private val fx = object : RecordingPrefs.Effects {
        override fun pickBookApp() { log += "app" }
        override fun pickDefaultBook() { log += "book" }
        override fun pickBaseCurrency() { log += "base" }
        override fun pickCurrencies() { log += "currencies" }
        override fun openRemarkFormat() { log += "remark" }
    }
    private val store = MapPrefStore(mutableMapOf("delayedSyncThreshold" to 30, "autoGroupTimeThreshold" to 5))
    private val c = RecordingPrefs.controller(store, fx)

    @Test fun manualSyncResetsAndDisablesDelay() {
        val delay = c.find("delayedSyncThreshold")
        assertTrue(delay.enabled())
        c.toggle(c.find("manualSync") as SwitchPref, true)
        assertEquals(0, store.int("delayedSyncThreshold"))
        assertFalse(delay.enabled())
    }

    @Test fun groupThresholdMustBePositive() {
        store.setBool("autoGroup", true)
        val p = c.find("autoGroupTimeThreshold") as TextPref
        c.click(p); c.submitEdit("0")
        assertNotNull(c.editing)
        c.submitEdit("10")
        assertEquals(10, store.int("autoGroupTimeThreshold"))
    }

    @Test fun assetDependencies() {
        val currency = c.find("featureMultiCurrency")
        val base = c.find("baseCurrency")
        assertFalse(currency.enabled())
        c.toggle(c.find("featureAssetManage") as SwitchPref, true)
        assertTrue(currency.enabled()); assertFalse(base.enabled())
        c.toggle(currency as SwitchPref, true)
        assertTrue(base.enabled())
        c.toggle(c.find("autoAssetMapping") as SwitchPref, true)
        c.toggle(c.find("featureAssetManage") as SwitchPref, false)
        assertFalse(store.bool("autoAssetMapping"))
        assertFalse(base.enabled())
    }

    @Test fun clicksDispatch() {
        c.click(c.find("bookApp")); c.click(c.find("remarkFormat"))
        c.click(c.find("defaultBook")) // 多账本未开启，不可点
        store.setBool("featureMultiBook", true)
        c.click(c.find("defaultBook"))
        assertEquals(listOf("app", "remark", "book"), log)
    }
}
