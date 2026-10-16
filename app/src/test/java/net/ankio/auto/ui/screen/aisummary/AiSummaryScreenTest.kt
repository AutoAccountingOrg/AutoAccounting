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

package net.ankio.auto.ui.screen.aisummary

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.AnalysisTaskStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AiSummaryScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun onlyCompletedOpensAndLongPressDeletes() {
        val opened = mutableListOf<Long>()
        val vm = AiSummaryViewModel(FakeAnalysisRepo(task(1), task(2, AnalysisTaskStatus.PROCESSING)), autoRefreshMs = 0)
        compose.setContent { TestTheme { AiSummaryScreen(vm, {}, { opened += it }) } }
        compose.onNodeWithTag(AiSummaryTags.status(1), useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(AiSummaryTags.row(1)).performClick()
        compose.onNodeWithTag(AiSummaryTags.row(2)).performClick()
        assertEquals(listOf(1L), opened)
        compose.onNodeWithTag(AiSummaryTags.row(2)).performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals(2L, vm.pendingDelete?.id)
        compose.onNodeWithTag(AiSummaryTags.CLEAR).performClick()
        assertTrue(vm.confirmClear)
    }
}
