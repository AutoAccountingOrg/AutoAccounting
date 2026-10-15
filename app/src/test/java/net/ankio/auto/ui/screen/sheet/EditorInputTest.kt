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
package net.ankio.auto.ui.screen.sheet

import android.text.InputType
import androidx.compose.ui.text.input.KeyboardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorInputTest {
    @Test fun passwordMaskedUnlessDebug() {
        val pwd = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        assertTrue(editorInputSpec(pwd, false).masked)
        assertFalse(editorInputSpec(pwd, true).masked)
        assertEquals(KeyboardType.Password, editorInputSpec(pwd, true).keyboard.keyboardType)
    }

    @Test fun numberKinds() {
        assertEquals(KeyboardType.Number, editorInputSpec(InputType.TYPE_CLASS_NUMBER, false).keyboard.keyboardType)
        assertEquals(KeyboardType.Decimal, editorInputSpec(InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL, false).keyboard.keyboardType)
        assertEquals(KeyboardType.Text, editorInputSpec(InputType.TYPE_CLASS_TEXT, false).keyboard.keyboardType)
        assertFalse(editorInputSpec(InputType.TYPE_CLASS_TEXT, false).masked)
    }
}
