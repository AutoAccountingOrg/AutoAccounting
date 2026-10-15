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

package net.ankio.auto.ui.screen.whitelist

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.testing.field
import net.ankio.auto.ui.screen.common.ListTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AppWhiteListScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun tapRowTogglesAndSearchFilters() {
        val repo = FakeWhiteListRepository()
        val vm = AppWhiteListViewModel(repo)
        compose.setContent { TestTheme { AppWhiteListScreen(vm, {}) } }
        compose.onNodeWithTag(WhiteListTags.INFO).assertExists()
        compose.onNodeWithTag(WhiteListTags.row("com.tencent.mm")).performClick()
        assertTrue("com.tencent.mm" in repo.whiteList)
        compose.field(ListTags.SEARCH).performTextInput("game")
        compose.waitForIdle()
        assertEquals(listOf("com.zzz.game"), vm.apps.map { it.packageName })
        compose.onNodeWithTag(WhiteListTags.row("com.tencent.mm")).assertDoesNotExist()
    }
}
