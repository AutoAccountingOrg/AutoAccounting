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

package net.ankio.auto.ui.screen.bill

import android.app.Application
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.ui.models.OrderGroup
import net.ankio.auto.ui.screen.common.BillRowPrefs
import net.ankio.auto.ui.screen.common.BillRowTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BillScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun editMoreDeleteSearchClear() {
        val repo = FakeBillRepository(listOf(OrderGroup("2026-03-05", listOf(bill(1), bill(2)))))
        val vm = BillViewModel(repo, searchDebounceMs = 0).apply { reload() }
        val events = mutableListOf<String>()
        val prefs = BillRowPrefs(assetManage = true, baseCurrency = "CNY", flagNotCount = false, flagNotBudget = false, showMore = true, multiCurrency = false, expenseRed = true)
        compose.setContent {
            TestTheme { BillScreen(vm, null, { events += "edit${it.id}" }, { events += "more${it.id}" }, { events += "month" }, { events += "sync" }, prefs) }
        }
        compose.onNodeWithTag(BillRowTags.row(1)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(BillRowTags.more(2)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(BillTags.SYNC).performClick()
        assertEquals(listOf("edit1", "more2", "sync"), events)
        compose.onNodeWithTag(BillRowTags.row(2)).performTouchInput { longClick() }
        assertEquals(2L, vm.pendingDelete?.id)
        vm.cancelDelete()
        compose.onNodeWithTag(BillTags.SEARCH).performClick()
        assertTrue(vm.searching)
        compose.onNodeWithTag(BillTags.CLEAR).performClick()
        assertTrue(vm.confirmClear)
        // 设计稿胶囊筛选：同步状态可切换
        compose.onNodeWithTag(BillTags.chip(org.ezbook.server.constant.BillState.Synced.name)).performClick()
        assertEquals(org.ezbook.server.constant.BillState.Synced, vm.state)
        compose.onNodeWithTag(BillTags.chip(org.ezbook.server.constant.BillState.Synced.name)).performClick()
        assertEquals(null, vm.state)
    }
}
