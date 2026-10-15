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

package net.ankio.auto.ui.screen.categorymap

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.ui.screen.common.ListTags
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CategoryMapScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun emptyState() {
        compose.setContent { TestTheme { CategoryMapScreen(CategoryMapViewModel(FakeCategoryMapRepository(0)), {}, {}) } }
        compose.onNodeWithTag(ListTags.EMPTY).assertExists()
    }

    @Test fun clickRowInvokesEdit() {
        var edited: Long? = null
        compose.setContent { TestTheme { CategoryMapScreen(CategoryMapViewModel(FakeCategoryMapRepository(3)), {}, { edited = it.id }) } }
        compose.onNodeWithText("raw2").assertExists()
        compose.onNodeWithTag(CategoryMapTags.row(2)).performClick()
        assertEquals(2L, edited)
    }
}
