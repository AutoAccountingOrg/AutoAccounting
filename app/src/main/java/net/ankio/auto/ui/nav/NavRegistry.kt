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
package net.ankio.auto.ui.nav

import androidx.fragment.app.Fragment
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.R
import net.ankio.auto.ui.fragment.*
import net.ankio.auto.ui.fragment.settings.*

/** 目的地：纯 Compose 页面，或尚未迁移的 Fragment */
sealed interface NavDest {
    class Page(val create: () -> ComposePage) : NavDest
    class FragmentDest(val clazz: Class<out Fragment>) : NavDest
}

/** 目的地 id → 页面；路由字符串与之互转 */
object NavRegistry {
    val destinations: Map<Int, NavDest> = mapOf(
        R.id.homeFragment to NavDest.FragmentDest(HomeFragment::class.java),
        R.id.dataFragment to NavDest.FragmentDest(DataFragment::class.java),
        R.id.ruleFragment to NavDest.FragmentDest(RuleManageFragment::class.java),
        R.id.RuleEditV3Fragment to NavDest.FragmentDest(RuleEditV3Fragment::class.java),
        R.id.logFragment to NavDest.FragmentDest(LogFragment::class.java),
        R.id.orderFragment to NavDest.FragmentDest(BillFragment::class.java),
        R.id.settingFragment to NavDest.FragmentDest(SettingFragment::class.java),
        R.id.recordingPreferenceFragment to NavDest.FragmentDest(RecordingPreferenceFragment::class.java),
        R.id.interactionPreferenceFragment to NavDest.FragmentDest(InteractionPreferenceFragment::class.java),
        R.id.pageSignaturesFragment to NavDest.FragmentDest(PageSignaturesFragment::class.java),
        R.id.aiAssistantPreferenceFragment to NavDest.FragmentDest(AIAssistantPreferenceFragment::class.java),
        R.id.dataManagementPreferenceFragment to NavDest.FragmentDest(DataManagementPreferenceFragment::class.java),
        R.id.systemPreferenceFragment to NavDest.FragmentDest(SystemPreferenceFragment::class.java),
        R.id.aboutPreferenceFragment to NavDest.FragmentDest(AboutPreferenceFragment::class.java),
        R.id.aiConfigFragment to NavDest.FragmentDest(AiConfigFragment::class.java),
        R.id.remarkFormatFragment to NavDest.FragmentDest(RemarkFormatFragment::class.java),
        R.id.bookFragment to NavDest.FragmentDest(BookFragment::class.java),
        R.id.bookEditFragment to NavDest.FragmentDest(BookEditFragment::class.java),
        R.id.categoryFragment to NavDest.FragmentDest(CategoryFragment::class.java),
        R.id.categoryEditFragment to NavDest.FragmentDest(CategoryEditFragment::class.java),
        R.id.categoryMapFragment to NavDest.FragmentDest(CategoryMapFragment::class.java),
        R.id.assetFragment to NavDest.FragmentDest(AssetFragment::class.java),
        R.id.assetEditFragment to NavDest.FragmentDest(AssetEditFragment::class.java),
        R.id.assetMapFragment to NavDest.FragmentDest(AssetMapFragment::class.java),
        R.id.tagFragment to NavDest.FragmentDest(TagFragment::class.java),
        R.id.tagEditFragment to NavDest.FragmentDest(TagEditFragment::class.java),
        R.id.dataFilterFragment to NavDest.FragmentDest(DataFilterFragment::class.java),
        R.id.appWhiteListFragment to NavDest.FragmentDest(AppWhiteListFragment::class.java),
        R.id.aiSummaryFragment to NavDest.FragmentDest(AiSummaryFragment::class.java),
        R.id.analysisDetailFragment to NavDest.FragmentDest(AnalysisDetailFragment::class.java),
        R.id.statisticFragment to NavDest.FragmentDest(SummaryWebViewFragment::class.java),
        R.id.categoryRuleEditFragment to NavDest.FragmentDest(CategoryRuleEditFragment::class.java),
        R.id.uiSettingsFragment to NavDest.FragmentDest(UiSettingsFragment::class.java),
    )

    const val TABS = "tabs"
    const val PAGE = "page/{dest}/{n}"
    const val ARGS_KEY = "args"

    fun route(dest: Int, n: Int): String {
        require(dest in destinations) { "Unknown destination $dest" }
        return "page/$dest/$n"
    }

    fun destOf(dest: Int): NavDest =
        destinations[dest] ?: error("Unknown destination $dest")
}
