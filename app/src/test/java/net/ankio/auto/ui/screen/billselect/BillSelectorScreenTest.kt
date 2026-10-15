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
package net.ankio.auto.ui.screen.billselect

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.runBlocking
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.db.model.BookBillModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private fun bill(id: String) = BookBillModel().apply { remoteId = id; category = "cat$id"; money = 1.5 }

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BillSelectorScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun st(multi: Boolean, init: List<String>) =
        BillSelectorState(multi, init) { listOf(bill("a"), bill("b"), bill("c")) }.also { runBlocking { it.refresh() } }

    @Test fun staleIdsPruned() { assertEquals(listOf("a"), st(true, listOf("a", "gone")).selected) }

    @Test fun singleReplacesMultiAccumulates() {
        val s = st(false, listOf("a")); s.toggle("b"); assertEquals(listOf("b"), s.selected)
        val m = st(true, listOf("a")); m.toggle("b"); m.toggle("a"); assertEquals(listOf("b"), m.selected)
    }

    @Test fun clickAndConfirm() {
        var got: List<String>? = null
        val s = st(true, emptyList())
        compose.setContent { TestTheme { BillSelector(s) { got = it } } }
        compose.onNodeWithTag(BillSelectorTags.row("c")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(BillSelectorTags.row("a")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(BillSelectorTags.OK).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("c", "a"), got)
    }
}
