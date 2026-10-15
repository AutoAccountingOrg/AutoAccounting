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
import net.ankio.auto.R
import net.ankio.auto.ui.fragment.*
import net.ankio.auto.ui.fragment.settings.*

/** 目的地 id → 页面 Fragment；路由字符串与之互转 */
object NavRegistry {
    val destinations: Map<Int, Class<out Fragment>> = mapOf(
        R.id.homeFragment to HomeFragment::class.java,
        R.id.dataFragment to DataFragment::class.java,
        R.id.ruleFragment to RuleManageFragment::class.java,
        R.id.RuleEditV3Fragment to RuleEditV3Fragment::class.java,
        R.id.logFragment to LogFragment::class.java,
        R.id.orderFragment to BillFragment::class.java,
        R.id.settingFragment to SettingFragment::class.java,
        R.id.recordingPreferenceFragment to RecordingPreferenceFragment::class.java,
        R.id.interactionPreferenceFragment to InteractionPreferenceFragment::class.java,
        R.id.pageSignaturesFragment to PageSignaturesFragment::class.java,
        R.id.aiAssistantPreferenceFragment to AIAssistantPreferenceFragment::class.java,
        R.id.dataManagementPreferenceFragment to DataManagementPreferenceFragment::class.java,
        R.id.systemPreferenceFragment to SystemPreferenceFragment::class.java,
        R.id.aboutPreferenceFragment to AboutPreferenceFragment::class.java,
        R.id.aiConfigFragment to AiConfigFragment::class.java,
        R.id.remarkFormatFragment to RemarkFormatFragment::class.java,
        R.id.bookFragment to BookFragment::class.java,
        R.id.bookEditFragment to BookEditFragment::class.java,
        R.id.categoryFragment to CategoryFragment::class.java,
        R.id.categoryEditFragment to CategoryEditFragment::class.java,
        R.id.categoryMapFragment to CategoryMapFragment::class.java,
        R.id.assetFragment to AssetFragment::class.java,
        R.id.assetEditFragment to AssetEditFragment::class.java,
        R.id.assetMapFragment to AssetMapFragment::class.java,
        R.id.tagFragment to TagFragment::class.java,
        R.id.tagEditFragment to TagEditFragment::class.java,
        R.id.dataFilterFragment to DataFilterFragment::class.java,
        R.id.appWhiteListFragment to AppWhiteListFragment::class.java,
        R.id.aiSummaryFragment to AiSummaryFragment::class.java,
        R.id.analysisDetailFragment to AnalysisDetailFragment::class.java,
        R.id.statisticFragment to SummaryWebViewFragment::class.java,
        R.id.categoryRuleEditFragment to CategoryRuleEditFragment::class.java,
        R.id.uiSettingsFragment to UiSettingsFragment::class.java,
    )

    const val TABS = "tabs"
    const val PAGE = "page/{dest}/{n}"
    const val ARGS_KEY = "args"

    fun route(dest: Int, n: Int): String {
        require(dest in destinations) { "Unknown destination $dest" }
        return "page/$dest/$n"
    }

    fun fragmentOf(dest: Int): Class<out Fragment> =
        destinations[dest] ?: error("Unknown destination $dest")
}
