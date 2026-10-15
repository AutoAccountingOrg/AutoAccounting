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
package net.ankio.auto.ui.screen.update

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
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
class UpdateSheetScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun plainTextLineBreaks() {
        assertEquals("a<br>b", updateLogHtml("a\nb"))
        assertEquals("<b>x</b>\n", updateLogHtml("<b>x</b>\n"))
    }

    @Test fun showsVersionAndUpdates() {
        var n = 0
        compose.setContent { TestTheme { UpdateSheet("App", "4.1.0", "2026-10-01", "<b>fix</b>") { n++ } } }
        compose.onNodeWithText("4.1.0").assertExists()
        compose.onNodeWithText("fix").assertExists()
        compose.onNodeWithTag(UpdateSheetTags.UPDATE).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, n)
    }
}
