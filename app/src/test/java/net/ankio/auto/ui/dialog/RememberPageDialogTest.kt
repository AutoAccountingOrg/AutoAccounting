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
package net.ankio.auto.ui.dialog

import org.junit.Assert.assertEquals
import org.junit.Test

class RememberPageDialogTest {
    @Test fun displayNameFallsBack() {
        assertEquals("u", RememberPageDialog.displayName(" ", "u"))
        assertEquals("a.B", RememberPageDialog.displayName("a.B", "u"))
    }

    @Test fun signatureFields() {
        val s = RememberPageDialog.signature("p", "a", "f")
        assertEquals(listOf("p", "a", "f"), listOf(s.packageName, s.activityName, s.structureFingerprint))
    }
}
