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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class InteractionPrefsTest {
    private val store = MapPrefStore()
    private var restarts = 0
    private var opened = 0
    private val c = InteractionPrefs.controller(store, { restarts++ }, { opened++ })

    @Test fun backTapRestartsService() {
        c.toggle(c.find("ocrBackTapTrigger") as SwitchPref, true)
        assertEquals(1, restarts)
        c.toggle(c.find("ocrShowAnimation") as SwitchPref, true)
        assertEquals(1, restarts)
    }

    @Test fun timeoutValidation() {
        assertEquals(15, InteractionPrefs.parseTimeout(" 15 "))
        assertNull(InteractionPrefs.parseTimeout("-1"))
        assertNull(InteractionPrefs.parseTimeout("x"))
        val p = c.find("floatTimeoutOff") as TextPref
        c.click(p); c.submitEdit("-3")
        assertNotNull(c.editing)
        c.submitEdit("30")
        assertNull(c.editing)
        assertEquals(30, store.int("floatTimeoutOff"))
    }

    @Test fun choicesAndNavigation() {
        c.choose(c.find("toastPosition") as ChoicePref, "top")
        assertEquals("top", store.str("toastPosition"))
        c.click(c.find("pageSignatures"))
        assertEquals(1, opened)
    }
}
