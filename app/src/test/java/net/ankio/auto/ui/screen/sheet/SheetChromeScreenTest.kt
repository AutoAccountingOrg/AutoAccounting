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
import androidx.compose.material3.Text
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.testing.TestTheme
import net.ankio.theme.ThemeSettings
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w400dp-h800dp-mdpi")
class SheetChromeScreenTest {
    @get:Rule val compose = createComposeRule()

    @Before fun setUp() { ThemeSettings.init(ApplicationProvider.getApplicationContext<Application>()) }

    @Test fun roundStyleFloatsWithMargin() {
        compose.setContent { TestTheme { SheetChrome(round = true, navBarPx = 0, background = androidx.compose.ui.graphics.Color.White) { Text("body") } } }
        compose.onNodeWithText("body").assertExists()
        val b = compose.onNodeWithTag(SHEET_CHROME_TAG).getBoundsInRoot()
        assertEquals(20.dp, b.left)
    }

    @Test fun flatStyleIsEdgeToEdge() {
        compose.setContent { TestTheme { SheetChrome(round = false, navBarPx = 0, background = androidx.compose.ui.graphics.Color.White) { Text("body") } } }
        val b = compose.onNodeWithTag(SHEET_CHROME_TAG).getBoundsInRoot()
        assertEquals(0.dp, b.left)
    }
}
