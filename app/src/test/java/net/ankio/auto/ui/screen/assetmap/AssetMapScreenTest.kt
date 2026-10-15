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

package net.ankio.auto.ui.screen.assetmap

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.performClick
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
class AssetMapScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun editMoveDeleteReapply() {
        val repo = FakeAssetMapRepository(amap(1, "a"), amap(2, "b", regex = true))
        val vm = AssetMapViewModel(repo)
        val edits = mutableListOf<Long?>()
        compose.setContent { TestTheme { AssetMapScreen(vm, {}) { edits += it?.id } } }
        compose.onNodeWithTag(AssetMapTags.row(1)).performClick()
        compose.onNodeWithTag(AssetMapTags.ADD).performClick()
        assertEquals(listOf(1L, null), edits)
        compose.onNodeWithTag(AssetMapTags.down(1)).performClick()
        assertEquals(listOf("b", "a"), repo.sorts.single())
        compose.onNodeWithTag(AssetMapTags.delete(2)).performClick()
        assertTrue(vm.pendingDelete?.id == 2L)
        vm.cancelDelete()
        compose.onNodeWithTag(AssetMapTags.REAPPLY).performClick()
        assertTrue(vm.confirmReapply)
    }

    @Test fun iconButtonsHaveA11yLabels() {
        val vm = AssetMapViewModel(FakeAssetMapRepository(amap(1, "a"), amap(2, "b")))
        compose.setContent { TestTheme { AssetMapScreen(vm, {}) {} } }
        compose.onNodeWithContentDescription("Add").assertExists()
        compose.onNodeWithContentDescription("Back").assertExists()
        compose.onAllNodesWithContentDescription("Move up").assertCountEquals(2)
        compose.onAllNodesWithContentDescription("Move down").assertCountEquals(2)
    }
}
