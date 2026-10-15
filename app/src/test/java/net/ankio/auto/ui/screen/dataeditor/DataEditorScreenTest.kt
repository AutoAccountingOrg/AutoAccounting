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

package net.ankio.auto.ui.screen.dataeditor

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import net.ankio.auto.R
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.testing.field
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

class DataEditorStateTest {
    @Test fun replace() {
        val s = DataEditorState("card 1234 paid")
        assertEquals(R.string.no_empty, s.replace())
        s.raw = "9999"; s.target = "x"
        assertEquals(R.string.no_replace, s.replace())
        s.raw = "1234"; s.target = "****"
        assertNull(s.replace())
        assertEquals("card **** paid", s.content)
    }
}

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DataEditorScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun replaceAndConfirm() {
        val s = DataEditorState("a 123 b")
        val out = mutableListOf<String>(); val errs = mutableListOf<Int>()
        compose.setContent { TestTheme { DataEditor(s, { errs += it }, { out += it }, {}) } }
        compose.onNodeWithTag(DataEditorTags.REPLACE).performSemanticsAction(SemanticsActions.OnClick)
        compose.field(DataEditorTags.RAW).performTextInput("123")
        compose.field(DataEditorTags.TARGET).performTextInput("*")
        compose.onNodeWithTag(DataEditorTags.REPLACE).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(DataEditorTags.OK).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(R.string.no_empty), errs)
        assertEquals(listOf("a * b"), out)
    }
}
