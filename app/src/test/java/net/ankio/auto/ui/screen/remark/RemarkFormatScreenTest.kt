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

package net.ankio.auto.ui.screen.remark

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RemarkFormatScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun clickPlaceholdersThenSave() {
        var saved = ""
        var done = false
        compose.setContent {
            TestTheme {
                RemarkFormatScreen(
                    RemarkFormatViewModel(load = { "" }, persist = { saved = it }),
                    onBack = {},
                    onSaved = { done = true },
                )
            }
        }
        compose.onNodeWithTag(RemarkFormatTags.placeholder("【商户名称】")).performScrollTo().performClick()
        compose.onNodeWithTag(RemarkFormatTags.placeholder("【金额】")).performScrollTo().performClick()
        compose.onNodeWithTag(RemarkFormatTags.SAVE).performClick()

        assertEquals("【商户名称】【金额】", saved)
        assertEquals(true, done)
    }

    @Test
    fun usesDesignBackTopBar() {
        var back = 0
        compose.setContent {
            TestTheme { RemarkFormatScreen(RemarkFormatViewModel(load = { "" }, persist = {}), onBack = { back++ }, onSaved = {}) }
        }
        compose.onNodeWithTag(net.ankio.auto.ui.screen.common.BackTopBarTags.TITLE, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(net.ankio.auto.ui.screen.common.BackTopBarTags.BACK).performClick()
        assertEquals(1, back)
    }
}
