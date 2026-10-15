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
package net.ankio.auto.ui.screen.apppick

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private val a = AppEntry("p.a", "A", "d", "", "https://a", installed = true)
private val b = AppEntry("p.b", "B", "d", "", "https://b", installed = false)
private val c = AppEntry("p.c", "C", "d", "", "", installed = false)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppPickerScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun clickRules() {
        assertEquals(AppClick.Select("p.a"), appClick(a))
        assertEquals(AppClick.OpenLink("https://b"), appClick(b))
        assertEquals(AppClick.Select("p.c"), appClick(c))
    }

    @Test fun rowsDispatch() {
        val got = mutableListOf<AppClick>()
        compose.setContent { TestTheme { AppPicker(listOf(a, b), "p.a") { got += it } } }
        compose.onNodeWithTag(AppPickerTags.row("p.b")).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(AppPickerTags.row("p.a")).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(AppClick.OpenLink("https://b"), AppClick.Select("p.a")), got)
    }
}
