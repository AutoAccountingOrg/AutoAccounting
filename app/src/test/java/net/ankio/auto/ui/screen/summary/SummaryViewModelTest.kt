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

package net.ankio.auto.ui.screen.summary

import net.ankio.auto.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.util.Calendar

class SummaryViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private fun ms(y: Int, m: Int, d: Int) = Calendar.getInstance().apply { clear(); set(y, m - 1, d) }.timeInMillis

    @Test fun fullMonthName() {
        assertEquals("2026年2月", summaryPeriodName(ms(2026, 2, 1), ms(2026, 2, 28)))
        assertEquals("2026-02-01 ~ 2026-02-10", summaryPeriodName(ms(2026, 2, 1), ms(2026, 2, 10)))
    }

    @Test fun loadsOnlyAfterWebReadyAndOnRangeChange() {
        val calls = mutableListOf<String>()
        val vm = SummaryViewModel(ms(2026, 2, 1), ms(2026, 2, 28)) { _, _, p -> calls += p; mapOf("a" to 1) }
        assertTrue(calls.isEmpty())
        val js = mutableListOf<String>()
        vm.runJs = { js += it }
        assertEquals(listOf("2026年2月"), calls)
        assertEquals("window.setJson({\"a\":1})", js.single())
        vm.setRange(ms(2026, 3, 1), ms(2026, 3, 5), "自定义")
        assertEquals("自定义", vm.label)
        assertEquals(2, js.size)
    }

    @Test fun privacyToggleSendsJs() {
        val vm = SummaryViewModel(0, 0) { _, _, _ -> null }
        val js = mutableListOf<String>()
        vm.runJs = { js += it }
        vm.togglePrivacy()
        assertEquals("togglePrivacyMode(true)", js.last())
    }
}
