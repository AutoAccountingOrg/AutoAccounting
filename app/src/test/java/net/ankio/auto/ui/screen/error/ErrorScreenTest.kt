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
package net.ankio.auto.ui.screen.error

import android.app.Application
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ErrorScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun summaryPrefersExceptionClass() {
        val trace = "java.lang.IllegalStateException: boom\n\tat a.b.C.d(C.kt:1)"
        assertEquals("IllegalStateException", errorSummary(trace, "?"))
    }

    @Test fun summaryFallsBackToFirstLineThenDefault() {
        assertEquals("plain message", errorSummary("\nplain message\nmore", "?"))
        assertEquals("?", errorSummary("  \n ", "?"))
    }

    @Test fun showsTextsAndRestarts() {
        var restarted = 0
        compose.setContent { TestTheme { ErrorScreen("NPE", "full trace", onRestart = { restarted++ }) } }
        compose.onNodeWithTag(ErrorTags.SUMMARY).assertTextEquals("NPE")
        compose.onNodeWithTag(ErrorTags.DETAIL, useUnmergedTree = true).assertTextEquals("full trace")
        compose.onNodeWithTag(ErrorTags.RESTART).performClick()
        assertEquals(1, restarted)
    }
}
