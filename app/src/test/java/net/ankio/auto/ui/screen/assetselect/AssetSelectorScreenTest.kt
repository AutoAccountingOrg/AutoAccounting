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

package net.ankio.auto.ui.screen.assetselect

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import kotlinx.coroutines.runBlocking
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.AssetsType
import org.ezbook.server.db.model.AssetsModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private fun asset(id: Long, type: AssetsType, sort: Int = 0) = AssetsModel().apply { this.id = id; this.type = type; this.sort = sort; name = "a$id" }

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AssetSelectorScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun filterAndSelect() {
        val state = AssetSelectorState { listOf(asset(3, AssetsType.BORROWER), asset(2, AssetsType.NORMAL, 1), asset(1, AssetsType.NORMAL, 0), asset(4, AssetsType.CREDIT)) }
        runBlocking { state.refresh(listOf(AssetsType.NORMAL, AssetsType.CREDIT)) }
        assertEquals(listOf(1L, 2L, 4L), state.assets.map { it.id })
        val picked = mutableListOf<Long>()
        compose.setContent { TestTheme { AssetSelectorList(state, true) { picked += it.id } } }
        compose.onNodeWithTag(AssetSelectorTags.row(3)).assertDoesNotExist()
        compose.onNodeWithTag(AssetSelectorTags.row(4)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf(4L), picked)
        runBlocking { state.refresh(emptyList()) }
        assertEquals(4, state.assets.size)
    }

    @Test fun titleAndCurrent() {
        val state = AssetSelectorState { listOf(asset(1, AssetsType.NORMAL), asset(2, AssetsType.NORMAL)) }
        kotlinx.coroutines.runBlocking { state.refresh(emptyList()) }
        compose.setContent { TestTheme { AssetSelectorList(state, false, title = "Pick", current = "a2") {} } }
        compose.onNodeWithTag(AssetSelectorTags.TITLE).assertExists()
        compose.onNodeWithTag(AssetSelectorTags.row(2)).assertIsSelected()
    }
}
