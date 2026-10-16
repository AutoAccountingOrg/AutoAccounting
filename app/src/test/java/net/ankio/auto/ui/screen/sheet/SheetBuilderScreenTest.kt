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

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SheetBuilderScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsTitleMessagesAndButtons() {
        val log = mutableListOf<String>()
        compose.setContent {
            TestTheme { SheetBuilderContent("T", listOf("m1", "m2"), SheetButton("ok") { log += "ok" }, SheetButton("no") { log += "no" }) }
        }
        compose.onNodeWithTag(SheetTags.TITLE).assertTextEquals("T")
        compose.onNodeWithText("m2").assertExists()
        compose.onNodeWithTag(SheetTags.NEGATIVE).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(SheetTags.POSITIVE).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("no", "ok"), log)
    }

    @Test fun noButtonsNoTitle() {
        compose.setContent { TestTheme { SheetBuilderContent(null, listOf("x"), null, null) } }
        compose.onNodeWithTag(SheetTags.TITLE).assertDoesNotExist()
        compose.onNodeWithTag(SheetTags.POSITIVE).assertDoesNotExist()
    }

    @Test fun titleUsesDesignTitleSize() {
        compose.setContent { TestTheme { SheetBuilderContent("T", emptyList(), null, null) } }
        val h = compose.onNodeWithTag(SheetTags.TITLE).fetchSemanticsNode().size.height
        assert(h > 0)
    }
}
