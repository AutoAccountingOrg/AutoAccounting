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
package net.ankio.auto.ui.screen.currencyselect

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.runBlocking
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.db.model.CurrencyModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val rates = mapOf("CNY" to CurrencyModel("CNY", "CNY", 1.0), "USD" to CurrencyModel("USD", "CNY", 7.1), "JPY" to CurrencyModel("JPY", "CNY", 0.05))
private val names = mapOf("USD" to "US Dollar", "JPY" to "Yen")

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CurrencySelectorScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun st(single: Boolean, filter: Set<String>? = null, sel: Set<String> = emptySet()) =
        CurrencySelectorState(single, "CNY", sel, filter, { names[it] }) { rates }.also { runBlocking { it.refresh() } }

    @Test fun filterFillsMissingAndSearchByName() {
        val s = st(false, setOf("USD", "EUR"), setOf("EUR"))
        assertEquals(listOf("EUR", "USD"), s.visible.map { it.code })
        s.query = "dollar"; assertEquals(listOf("USD"), s.visible.map { it.code })
        assertTrue(!s.showRate(rates.getValue("CNY")) && s.showRate(rates.getValue("USD")))
        assertEquals("7.10", formatRate(7.1)); assertEquals("0.0500", formatRate(0.05)); assertEquals("150", formatRate(150.0))
    }

    @Test fun failedLoadIsError() {
        val s = CurrencySelectorState(true, "", emptySet(), null, { null }) { null }
        runBlocking { s.refresh() }
        assertTrue(s.error); assertTrue(s.models.isEmpty())
    }

    @Test fun singleClickReturns() {
        var got: List<String>? = null
        val s = st(true)
        compose.setContent { TestTheme { CurrencySelector(s) { got = it.map { m -> m.code } } } }
        compose.onNodeWithTag(CurrencySelectorTags.row("JPY")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("JPY"), got)
    }

    @Test fun multiToggleConfirm() {
        var got: List<String>? = null
        val s = st(false, sel = setOf("CNY"))
        compose.setContent { TestTheme { CurrencySelector(s) { got = it.map { m -> m.code } } } }
        compose.onNodeWithTag(CurrencySelectorTags.row("USD")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(CurrencySelectorTags.row("CNY")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(CurrencySelectorTags.OK).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("USD"), got)
    }
}
