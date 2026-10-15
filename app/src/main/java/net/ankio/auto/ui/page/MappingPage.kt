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

package net.ankio.auto.ui.page

import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.ui.api.LocalAppNavigator
import net.ankio.auto.ui.screen.mapping.MappingScreen
import net.ankio.auto.ui.screen.mapping.MappingTab
import net.ankio.auto.utils.PrefManager

/** 映射（分类映射 / 资产映射 / 分类规则 合并为一页，分段切换）—— nav 宿主 */
class MappingPage : ComposePage() {
    @Composable
    override fun Content() {
        val navigator = LocalAppNavigator.current
        val tabs = remember { MappingTab.available(PrefManager.featureAssetManage) }
        val initial = MappingTab.entries.getOrNull(arguments?.getInt(ARG_TAB) ?: 0) ?: MappingTab.Category
        val pages = remember {
            mapOf(
                MappingTab.Category to CategoryMapPage(),
                MappingTab.Asset to AssetMapPage(),
                MappingTab.CategoryRule to RuleManagePage().also { it.arguments = Bundle().apply { putInt(RuleManagePage.ARG_TAB, 1) } },
            )
        }
        MappingScreen(tabs, initial, onBack = ::navigateUp) { tab -> pages.getValue(tab).Render(navigator) }
    }

    companion object {
        const val ARG_TAB = "tab"
        fun args(tab: MappingTab) = Bundle().apply { putInt(ARG_TAB, tab.ordinal) }
    }
}
