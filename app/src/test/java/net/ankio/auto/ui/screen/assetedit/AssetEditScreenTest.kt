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

package net.ankio.auto.ui.screen.assetedit

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.testing.field
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AssetEditScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun searchSelectSave() {
        val repo = FakeAssetEditRepository()
        val vm = AssetEditViewModel(0, repo, assetTypes(true))
        compose.setContent { TestTheme { AssetEditScreen(vm, {}) } }
        compose.field(AssetEditTags.SEARCH).performTextInput("招商")
        compose.onNodeWithTag(AssetEditTags.icon(0)).performClick()
        compose.onNodeWithTag(AssetEditTags.SAVE).performClick()
        assertEquals("招商银行", repo.saved.single().name)
    }
}
