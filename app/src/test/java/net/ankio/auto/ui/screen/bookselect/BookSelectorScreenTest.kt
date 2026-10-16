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
package net.ankio.auto.ui.screen.bookselect

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.runBlocking
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BookNameModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private fun book(id: Long, name: String) = BookNameModel().apply { this.id = id; this.name = name }

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BookSelectorScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun state(): BookSelectorState =
        BookSelectorState({ listOf(book(1, "a"), book(2, "b"), book(3, "def")) }, { "def" }).also { runBlocking { it.refresh() } }

    @Test fun defaultBookFirstThenIdDesc() {
        assertEquals(listOf(3L, 2L, 1L), state().books.map { it.id })
    }

    @Test fun loadFailureGivesEmpty() {
        val s = BookSelectorState({ error("x") }, { "" })
        runBlocking { s.refresh() }
        assertEquals(emptyList<BookNameModel>(), s.books)
    }

    @Test fun rowClickSelectsExpend() {
        val got = mutableListOf<Pair<Long, BillType>>()
        compose.setContent { TestTheme { BookSelectorList(state(), false) { b, t -> got += b.id to t } } }
        compose.onNodeWithTag(BookSelectorTags.row(2)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(2L to BillType.Expend), got)
    }

    @Test fun typeButtonsSelectType() {
        val got = mutableListOf<Pair<Long, BillType>>()
        compose.setContent { TestTheme { BookSelectorList(state(), true) { b, t -> got += b.id to t } } }
        compose.onNodeWithTag(BookSelectorTags.income(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(BookSelectorTags.expend(3)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(1L to BillType.Income, 3L to BillType.Expend), got)
    }

    @Test fun titleShownWhenGiven() {
        compose.setContent { TestTheme { BookSelectorList(state(), false, "Categories") { _, _ -> } } }
        compose.onNodeWithTag(BookSelectorTags.TITLE).assertTextEquals("Categories")
    }

    @Test fun noTitleByDefault() {
        compose.setContent { TestTheme { BookSelectorList(state(), false) { _, _ -> } } }
        compose.onNodeWithTag(BookSelectorTags.TITLE).assertDoesNotExist()
    }

    @Test fun currentBookChecked() {
        compose.setContent { TestTheme { BookSelectorList(state(), false, current = "b") { _, _ -> } } }
        compose.onNodeWithTag(BookSelectorTags.row(2)).assertIsSelected()
        compose.onNodeWithTag(BookSelectorTags.row(1)).assertIsNotSelected()
    }
}
