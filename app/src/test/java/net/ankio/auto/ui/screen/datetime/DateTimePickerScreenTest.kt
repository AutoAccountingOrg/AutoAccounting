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
package net.ankio.auto.ui.screen.datetime

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

private fun ms(y: Int, m: Int, d: Int, h: Int = 0, mi: Int = 0) =
    Calendar.getInstance().apply { set(y, m - 1, d, h, mi, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DateTimePickerScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun dayClampsAndWraps() {
        assertEquals(29, daysInMonth(2024, 2)); assertEquals(28, daysInMonth(2025, 2))
        val p = DateParts(2024, 1, 31)
        p.stepMonth(1); assertEquals(2, p.month); assertEquals(29, p.day)
        p.stepYear(1); assertEquals(28, p.day)
        p.stepDay(1); assertEquals(1, p.day)
        p.stepMonth(-2); assertEquals(12, p.month)
    }

    @Test fun rangeBoundsAndValidity() {
        val s = DateTimePickerState(PickerMode.RANGE, ms(2026, 10, 5, 13), ms(2026, 10, 3))
        assertEquals(ms(2026, 10, 5), s.rangeStart)
        assertFalse(s.rangeValid)
        s.endDate.stepDay(2); s.endDate.stepDay(1)
        assertTrue(s.rangeValid)
        assertEquals(ms(2026, 10, 6, 23, 59) + 59_999, s.rangeEnd)
    }

    @Test fun timeWrapsInUi() {
        val s = DateTimePickerState(PickerMode.TIME, ms(2026, 1, 1, 23, 59), 0)
        var ok = 0
        compose.setContent { TestTheme { DateTimePicker(s, "T", {}) { ok++ } } }
        compose.onNodeWithTag(DateTimePickerTags.up("h")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(DateTimePickerTags.up("mi")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(DateTimePickerTags.value("h")).assertTextEquals("00")
        compose.onNodeWithTag(DateTimePickerTags.value("y")).assertDoesNotExist()
        compose.onNodeWithTag(DateTimePickerTags.OK).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(0, 0, 1), listOf(s.hour, s.minute, ok))
    }
}
