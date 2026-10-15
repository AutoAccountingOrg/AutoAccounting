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

package net.ankio.auto.ui.screen.prefs

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import net.ankio.auto.R
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.testing.field
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PrefsScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun switchAndTextEdit() {
        val store = MapPrefStore()
        val c = PrefsController(listOf(PrefSection(R.string.setting_ai, listOf(
            SwitchPref("s", R.drawable.ic_ai, R.string.setting_ai_feature_available, null, { store.bool("s") }, { store.setBool("s", it) }),
            TextPref("t", R.drawable.icon_edit, R.string.setting_ai_summary_prompt, { store.str("t") }, { store.str("t") },
                { v -> (v.toIntOrNull() != null).also { ok -> if (ok) store.setStr("t", v) } }, numeric = true),
        ))))
        compose.setContent { TestTheme { PrefsScreen("t", c, {}) } }
        compose.onNodeWithTag(PrefsTags.item("s")).performClick()
        assertTrue(store.bool("s"))
        compose.onNodeWithTag(PrefsTags.item("t")).performScrollTo().performClick()
        compose.field(PrefsTags.EDIT_FIELD).performTextReplacement("abc")
        compose.onNodeWithTag(PrefsTags.EDIT_OK).performClick()
        assertTrue("非法输入应保持面板", c.editing != null)
        compose.field(PrefsTags.EDIT_FIELD).performTextReplacement("15")
        compose.onNodeWithTag(PrefsTags.EDIT_OK).performClick()
        compose.waitForIdle()
        assertEquals("15", store.str("t"))
    }

    @Test fun clickSummaryRefreshesOnInvalidate() {
        var app = "old.pkg"
        val c = PrefsController(listOf(PrefSection(R.string.setting_ai, listOf(
            ClickPref("app", R.drawable.ic_ai, R.string.setting_ai_feature_available, { app }, {}),
        ))))
        compose.setContent { TestTheme { PrefsScreen("t", c, {}) } }
        compose.onNodeWithText("old.pkg").assertExists()
        app = "new.pkg"
        compose.runOnIdle { c.invalidate() }
        compose.waitForIdle()
        compose.onNodeWithText("new.pkg").assertExists()
    }
}
