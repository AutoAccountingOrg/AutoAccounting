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

import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.R
import net.ankio.auto.ui.page.*
import net.ankio.auto.ui.page.settings.*

/** 目的地：纯 Compose 页面 */
sealed interface NavDest {
    class Page(val create: () -> ComposePage) : NavDest
}

/** 目的地 id → 页面；路由字符串与之互转 */
object NavRegistry {
    val destinations: Map<Int, NavDest> = mapOf(
        R.id.homePage to NavDest.Page(::HomeTabPage),
        R.id.dataPage to NavDest.Page(::DataPage),
        R.id.rulePage to NavDest.Page(::RuleManagePage),
        R.id.RuleEditV3Page to NavDest.Page(::RuleEditV3Page),
        R.id.logPage to NavDest.Page(::LogPage),
        R.id.orderPage to NavDest.Page(::BillPage),
        R.id.settingPage to NavDest.Page(::SettingPage),
        R.id.recognitionPage to NavDest.Page(::RecognitionPage),
        R.id.mappingPage to NavDest.Page(::MappingPage),
        R.id.recordingPreferencePage to NavDest.Page(::RecordingPreferencePage),
        R.id.interactionPreferencePage to NavDest.Page(::InteractionPreferencePage),
        R.id.pageSignaturesPage to NavDest.Page(::PageSignaturesPage),
        R.id.aiAssistantPreferencePage to NavDest.Page(::AIAssistantPreferencePage),
        R.id.dataManagementPreferencePage to NavDest.Page(::DataManagementPreferencePage),
        R.id.systemPreferencePage to NavDest.Page(::SystemPreferencePage),
        R.id.aboutPreferencePage to NavDest.Page(::AboutPreferencePage),
        R.id.aiConfigPage to NavDest.Page(::AiConfigPage),
        R.id.remarkFormatPage to NavDest.Page(::RemarkFormatPage),
        R.id.bookPage to NavDest.Page(::BookPage),
        R.id.bookEditPage to NavDest.Page(::BookEditPage),
        R.id.categoryPage to NavDest.Page(::CategoryPage),
        R.id.categoryEditPage to NavDest.Page(::CategoryEditPage),
        R.id.categoryMapPage to NavDest.Page(::CategoryMapPage),
        R.id.assetPage to NavDest.Page(::AssetPage),
        R.id.assetEditPage to NavDest.Page(::AssetEditPage),
        R.id.assetMapPage to NavDest.Page(::AssetMapPage),
        R.id.tagPage to NavDest.Page(::TagPage),
        R.id.tagEditPage to NavDest.Page(::TagEditPage),
        R.id.dataFilterPage to NavDest.Page(::DataFilterPage),
        R.id.appWhiteListPage to NavDest.Page(::AppWhiteListPage),
        R.id.aiSummaryPage to NavDest.Page(::AiSummaryPage),
        R.id.analysisDetailPage to NavDest.Page(::AnalysisDetailPage),
        R.id.statisticPage to NavDest.Page(::SummaryWebViewPage),
        R.id.categoryRuleEditPage to NavDest.Page(::CategoryRuleEditPage),
        R.id.uiSettingsPage to NavDest.Page(::UiSettingsPage),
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
