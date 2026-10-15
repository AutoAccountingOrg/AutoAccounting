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

package net.ankio.auto.ui.screen.category

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.BillType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class CategoryScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun expandEditDeleteSwitch() {
        val vm = CategoryViewModel(book("b1"), FakeCategoryRepository()).apply { refresh() }
        val targets = mutableListOf<CategoryEditTarget>()
        var switches = 0
        compose.setContent { TestTheme { CategoryScreen(vm, {}, { switches++ }) { targets += it } } }
        compose.onNodeWithTag(CategoryTags.parent(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(CategoryTags.child(3)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(CategoryTags.addChild(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(CategoryTags.edit(2)).performClick()
        compose.onNodeWithTag(CategoryTags.ADD).performClick()
        assertEquals(listOf(
            CategoryEditTarget(3, "r1", "餐饮"), CategoryEditTarget(0, "r1", "餐饮"),
            CategoryEditTarget(2, "-1", ""), CategoryEditTarget(0, "-1", ""),
        ), targets)
        compose.onNodeWithTag(CategoryTags.childDelete(3)).performClick()
        assertEquals(3L, vm.pendingDelete?.id)
        vm.cancelDelete()
        compose.onNodeWithTag(CategoryTags.SWITCH_BOOK).performClick()
        compose.onNodeWithTag(CategoryTags.RESTORE).performClick()
        assertEquals(1, switches); assertTrue(vm.confirmRestore)
        vm.cancelRestore()
        compose.onNodeWithTag(CategoryTags.type(BillType.Income)).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(BillType.Income, vm.type)
    }
}
