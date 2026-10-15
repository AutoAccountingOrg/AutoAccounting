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

package net.ankio.auto.ui.screen.setting

import android.app.Application
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.unit.height
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
class SettingScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun entriesNavigateAndProOpensSheet() {
        val opened = mutableListOf<SettingEntry>()
        val vm = SettingViewModel(FakeActivation())
        compose.setContent { TestTheme { SettingScreen(vm, {}, { opened += it }) } }
        compose.onNodeWithTag(SettingTags.entry(SettingEntry.Appearance)).performScrollTo().performClick()
        compose.onNodeWithTag(SettingTags.entry(SettingEntry.About)).performScrollTo().performClick()
        assertEquals(listOf(SettingEntry.Appearance, SettingEntry.About), opened)
        compose.onNodeWithTag(SettingTags.PRO).performScrollTo().performClick()
        assertTrue(vm.showActivate)
    }

    /** 设计稿分组：每组至少一项，且组内顺序与枚举一致 */
    @Test fun entriesAreGrouped() {
        SettingGroup.entries.forEach { g -> assertTrue(g.name, SettingEntry.entries.any { it.group == g }) }
        val order = SettingGroup.entries.flatMap { g -> SettingEntry.entries.filter { it.group == g } }
        assertEquals(SettingEntry.entries.toList(), order)
    }

    /** 规则更新计划为普通分组行：与设置项左右对齐、高度相近，不再使用大面积主色块 */
    @Test fun proRowMatchesSettingRows() {
        val vm = SettingViewModel(FakeActivation())
        compose.setContent { TestTheme { SettingScreen(vm, {}, {}) } }
        val pro = compose.onNodeWithTag(SettingTags.PRO).getUnclippedBoundsInRoot()
        val row = compose.onNodeWithTag(SettingTags.entry(SettingEntry.Recording)).getUnclippedBoundsInRoot()
        assertEquals(row.left.value, pro.left.value, 0.5f)
        assertEquals(row.right.value, pro.right.value, 0.5f)
        assertTrue("pro=${pro.height} row=${row.height}", pro.height.value <= row.height.value * 1.5f)
        val src = java.io.File("src/main/java/net/ankio/auto/ui/screen/setting/SettingScreen.kt").readText()
        assertTrue(!src.contains("primaryContainer"))
    }
}
