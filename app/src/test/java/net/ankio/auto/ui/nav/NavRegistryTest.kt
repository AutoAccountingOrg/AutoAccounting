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

import net.ankio.auto.R
import net.ankio.auto.ui.screen.home.HomeTabs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NavRegistryTest {
    @Test
    fun tabsAreRegistered() {
        HomeTabs.entries.forEach { assertTrue(it.name, it.dest in NavRegistry.destinations) }
    }

    @Test
    fun routeEncodesDestAndCounter() {
        assertEquals("page/${R.id.bookPage}/3", NavRegistry.route(R.id.bookPage, 3))
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownDestinationRejected() {
        NavRegistry.route(-1, 1)
    }

    @Test
    fun allDestinationsRegistered() {
        assertEquals(34, NavRegistry.destinations.size)
    }

    @Test
    fun pageDestinationsCreateFreshInstances() {
        NavRegistry.destinations.values.filterIsInstance<NavDest.Page>().forEach {
            assertTrue(it.create() !== it.create())
        }
    }

    /** 已迁移为纯 Compose 页面的目的地（不再经 AndroidFragment 承载） */
    private val pages = listOf<Int>(
        R.id.tagPage,
        R.id.tagEditPage,
        R.id.assetPage,
        R.id.assetEditPage,
        R.id.assetMapPage,
        R.id.appWhiteListPage,
        R.id.aiSummaryPage,
        R.id.rulePage,
        R.id.RuleEditV3Page,
        R.id.categoryRuleEditPage,
        R.id.orderPage,
        R.id.categoryEditPage,
        R.id.categoryMapPage,
        R.id.bookPage,
        R.id.dataFilterPage,
        R.id.pageSignaturesPage,
        R.id.remarkFormatPage,
        R.id.aiConfigPage,
        R.id.statisticPage,
        R.id.analysisDetailPage,
        R.id.bookEditPage,
        R.id.logPage,
        R.id.dataPage,
        R.id.recognitionPage,
        R.id.homePage,
        R.id.settingPage,
        R.id.aboutPreferencePage,
        R.id.categoryPage,
        R.id.recordingPreferencePage,
        R.id.interactionPreferencePage,
        R.id.aiAssistantPreferencePage,
        R.id.dataManagementPreferencePage,
        R.id.systemPreferencePage,
        R.id.uiSettingsPage,
        // MIGRATED_PAGES
    )

    @Test
    fun migratedDestinationsArePages() {
        pages.forEach { assertTrue("$it", NavRegistry.destOf(it) is NavDest.Page) }
    }
}
