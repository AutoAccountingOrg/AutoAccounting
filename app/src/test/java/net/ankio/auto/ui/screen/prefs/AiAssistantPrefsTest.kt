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
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAssistantPrefsTest {
    private val defaults = AiAssistantPrefs.promptDefaults.mapValues { "DEF_${it.key}" }
    private val store = MapPrefStore()
    private var opened = 0
    private val c = AiAssistantPrefs.controller(store, { opened++ }, defaults)

    @Test fun featuresDisabledUntilAvailable() {
        val bill = c.find("aiBillRecognition") as SwitchPref
        assertFalse(bill.enabled())
        c.toggle(bill, true)
        assertFalse(store.bool("aiBillRecognition"))
        c.toggle(c.find("featureAiAvailable") as SwitchPref, true)
        c.toggle(bill, true)
        assertTrue(store.bool("aiBillRecognition"))
    }

    @Test fun configAlwaysClickable() {
        c.click(c.find("aiConfig"))
        assertEquals(1, opened)
    }

    @Test fun blankPromptFallsBackToDefault() {
        store.setBool("featureAiAvailable", true)
        val p = c.find("aiSummaryPrompt") as TextPref
        assertEquals("DEF_aiSummaryPrompt", p.get())
        c.click(p)
        assertEquals(p, c.editing)
        c.submitEdit("   ")
        assertEquals("DEF_aiSummaryPrompt", store.str("aiSummaryPrompt"))
        assertNull(c.editing)
    }

    @Test fun previewTruncates() {
        assertEquals("a".repeat(100) + "...", previewText("a".repeat(150)))
        assertEquals("short", previewText("short"))
    }
}
