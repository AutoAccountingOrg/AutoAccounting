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

package net.ankio.auto.ui.screen.asset

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.AssetsType
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AssetScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun filterEditMoveDelete() {
        val repo = FakeAssetRepository(asset(1, "a", sort = 0), asset(2, "b", sort = 1), asset(3, "c", AssetsType.CREDIT))
        val vm = AssetViewModel(repo).apply { reload() }
        val edits = mutableListOf<Long>()
        compose.setContent { TestTheme { AssetScreen(vm, {}) { edits += it } } }
        compose.onNodeWithTag(AssetTags.row(2)).performClick()
        compose.onNodeWithTag(AssetTags.ADD).performClick()
        assertEquals(listOf(2L, 0L), edits)
        compose.onNodeWithTag(AssetTags.down(1)).performClick()
        assertEquals(listOf(2L, 1L, 3L), vm.items.map { it.id })
        compose.onNodeWithTag(AssetTags.delete(3)).performClick()
        assertEquals(3L, vm.pendingDelete?.id)
        vm.cancelDelete()
        compose.onNodeWithTag(AssetTags.filter(AssetsType.CREDIT)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(3L), vm.items.map { it.id })
    }
}
