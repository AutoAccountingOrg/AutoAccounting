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

package net.ankio.auto.ui.screen.tag

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.performSemanticsAction
import net.ankio.auto.testing.MainDispatcherRule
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
class TagScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun clickEditsCloseDeletesRestoreConfirms() {
        val edits = mutableListOf<Long>()
        val vm = TagViewModel(FakeTagRepository(tag(5, "午餐", "餐饮")))
        compose.setContent { TestTheme { TagScreen(vm, {}, { edits += it }) } }
        // Robolectric 无字体，文字宽度近 0，几何中心会落在删除图标上，故直接触发语义点击
        compose.onNodeWithTag(TagTags.chip(5)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(TagTags.ADD).performClick()
        assertEquals(listOf(5L, 0L), edits)
        compose.onNodeWithTag(TagTags.delete(5)).performClick()
        assertTrue(vm.pendingDelete != null)
        vm.cancelDelete()
        compose.onNodeWithTag(TagTags.RESTORE).performClick()
        assertTrue(vm.confirmRestore)
    }
}
