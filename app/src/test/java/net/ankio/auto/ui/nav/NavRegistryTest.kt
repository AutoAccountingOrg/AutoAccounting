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
        assertEquals("page/${R.id.bookFragment}/3", NavRegistry.route(R.id.bookFragment, 3))
    }

    @Test(expected = IllegalArgumentException::class)
    fun unknownDestinationRejected() {
        NavRegistry.route(-1, 1)
    }

    @Test
    fun allDestinationsRegistered() {
        assertEquals(33, NavRegistry.destinations.size)
    }

    @Test
    fun pageDestinationsCreateFreshInstances() {
        NavRegistry.destinations.values.filterIsInstance<NavDest.Page>().forEach {
            assertTrue(it.create() !== it.create())
        }
    }

    /** 已迁移为纯 Compose 页面的目的地（不再经 AndroidFragment 承载） */
    private val pages = listOf<Int>(
        R.id.tagFragment,
        R.id.tagEditFragment,
        R.id.assetFragment,
        R.id.assetEditFragment,
        R.id.assetMapFragment,
        R.id.appWhiteListFragment,
        R.id.aiSummaryFragment,
        R.id.ruleFragment,
        R.id.RuleEditV3Fragment,
        R.id.categoryRuleEditFragment,
        R.id.orderFragment,
        R.id.categoryEditFragment,
        R.id.categoryMapFragment,
        R.id.bookFragment,
        R.id.dataFilterFragment,
        R.id.pageSignaturesFragment,
        R.id.remarkFormatFragment,
        R.id.aiConfigFragment,
        R.id.statisticFragment,
        R.id.analysisDetailFragment,
        R.id.bookEditFragment,
        R.id.logFragment,
        R.id.dataFragment,
        R.id.homeFragment,
        R.id.settingFragment,
        R.id.aboutPreferenceFragment,
        R.id.categoryFragment,
        R.id.recordingPreferenceFragment,
        R.id.interactionPreferenceFragment,
        R.id.aiAssistantPreferenceFragment,
        R.id.dataManagementPreferenceFragment,
        R.id.systemPreferenceFragment,
        R.id.uiSettingsFragment,
        // MIGRATED_PAGES
    )

    @Test
    fun migratedDestinationsArePages() {
        pages.forEach { assertTrue("$it", NavRegistry.destOf(it) is NavDest.Page) }
    }
}
