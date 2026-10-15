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

package net.ankio.auto.ui.screen.datafilter

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import net.ankio.auto.testing.field
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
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
class DataFilterScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private class FakeStore(override var whitelist: String = "", override var blacklist: String = "") : DataFilterStore

    @Test
    fun editAndSave_persistsAndCallsBack() {
        val store = FakeStore("旧")
        var saved = false
        compose.setContent {
            TestTheme {
                DataFilterScreen(DataFilterViewModel(store), onBack = {}, onSaved = { saved = true })
            }
        }
        compose.field(DataFilterTags.WHITELIST).performTextReplacement("微信\n\n支付宝")
        compose.field(DataFilterTags.BLACKLIST).performTextReplacement("红包")
        compose.onNodeWithTag(DataFilterTags.SAVE).performClick()

        assertTrue(saved)
        assertEquals("微信\n支付宝", store.whitelist)
        assertEquals("红包", store.blacklist)
    }
}
