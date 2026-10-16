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

package net.ankio.auto.ui.screen.log

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.LogLevel
import org.ezbook.server.db.model.LogModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class LogScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun emptyShowsDesignHint() {
        val vm = LogViewModel(FakeLogRepository())
        compose.setContent { TestTheme { LogScreen(vm, {}, {}, {}) } }
        compose.waitForIdle()
        compose.onNodeWithText("Enable debug mode to record more details").assertExists()
    }

    @Test fun longPressCopiesShareAndClear() {
        val copied = mutableListOf<String>()
        var shared = 0
        val vm = LogViewModel(FakeLogRepository(LogModel(7, LogLevel.WARN, "x", message = "msg")))
        compose.setContent { TestTheme { LogScreen(vm, {}, { shared++ }, { copied += it }) } }
        compose.onNodeWithTag(LogTags.level("all")).assertExists()
        compose.onNodeWithTag(LogTags.level("ERROR")).assertExists()
        compose.onNodeWithTag(LogTags.row(7)).performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(listOf("msg"), copied)
        compose.onNodeWithTag(LogTags.SHARE).performClick()
        assertEquals(1, shared)
        compose.onNodeWithTag(LogTags.CLEAR).performClick()
        assertTrue(vm.confirmClear)
    }
}
