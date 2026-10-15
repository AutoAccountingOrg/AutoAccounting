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

package net.ankio.auto.ui.screen.book

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BookScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun defaultBookHidesSetDefaultAndAddOpensEditor() {
        var edited: Any? = "none"
        val vm = BookViewModel(FakeBookRepository(book(1, "a"), book(2, "b"), defaultBook = "a"))
        compose.setContent { TestTheme { BookScreen(vm, {}, { edited = it }) } }
        compose.onNodeWithTag(BookTags.setDefault(1)).assertDoesNotExist()
        compose.onNodeWithTag(BookTags.setDefault(2)).assertExists()
        compose.onNodeWithTag(BookTags.ADD).performClick()
        assertEquals(null, edited)
    }

    @Test fun deleteButtonOpensConfirm() {
        val vm = BookViewModel(FakeBookRepository(book(1, "a")))
        compose.setContent { TestTheme { BookScreen(vm, {}, {}) } }
        compose.onNodeWithTag(BookTags.delete(1)).performClick()
        assertTrue(vm.pendingDelete != null)
    }
}
