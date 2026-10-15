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

package net.ankio.auto.ui.screen.home.home

import android.app.Application
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import net.ankio.auto.testing.MainDispatcherRule
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.ui.screen.common.ConfirmTags
import net.ankio.auto.ui.screen.home.home.cards.book.BookCard
import net.ankio.auto.ui.screen.home.home.cards.book.BookCardTags
import net.ankio.auto.ui.screen.home.home.cards.book.HomeAction
import net.ankio.auto.ui.screen.home.home.cards.book.homeActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class HomePageScreenTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    @Test fun menuActionsAndHelpDoc() {
        val env = FakeHomeEnv(helpDocumentationOpened = false)
        val vm = HomeViewModel(env).apply { onResume() }
        val events = mutableListOf<String>()
        compose.setContent {
            TestTheme {
                HomePage(vm, { events += "explore" }, { events += "log" }, { events += "doc" }) {
                    BookCard("钱迹", "com.qj", null, true, homeActions(false, true, false),
                        { events += "app" }, { events += "sync" }, { events += it.name })
                }
            }
        }
        compose.onNodeWithTag(HomeTags.LOG).performClick()
        compose.onNodeWithTag(HomeTags.EXPLORE).performClick()
        compose.onNodeWithTag(BookCardTags.APP).performSemanticsAction(SemanticsActions.OnClick)
        compose.onNodeWithTag(BookCardTags.SYNC).performClick()
        compose.onNodeWithTag(BookCardTags.action(HomeAction.ASSET_MAP)).performSemanticsAction(SemanticsActions.OnClick)
        compose.onAllNodesWithTag(BookCardTags.action(HomeAction.TAG)).assertCountEquals(0)
        compose.onNodeWithTag(ConfirmTags.OK).performClick()
        assertEquals(listOf("log", "explore", "app", "sync", "ASSET_MAP", "doc"), events)
        assertTrue(env.helpDocumentationOpened)
    }

    /** 分区：小标题位于卡片上方，分区之间留 16dp 间距 */
    @Test fun sectionsHaveTitleAboveContentAndConsistentGap() {
        val vm = HomeViewModel(FakeHomeEnv(helpDocumentationOpened = true)).apply { onResume() }
        compose.setContent {
            TestTheme {
                HomePage(vm, {}, {}, {}) {
                    HomeSection("本月概览") { Box(Modifier.testTag("c1").size(40.dp)) }
                    HomeSection("快捷入口") { Box(Modifier.testTag("c2").size(40.dp)) }
                }
            }
        }
        val title = compose.onNodeWithText("本月概览").getUnclippedBoundsInRoot()
        val c1 = compose.onNodeWithTag("c1").getUnclippedBoundsInRoot()
        val s1 = compose.onNodeWithTag(HomeTags.section("本月概览")).getUnclippedBoundsInRoot()
        val s2 = compose.onNodeWithTag(HomeTags.section("快捷入口")).getUnclippedBoundsInRoot()
        assertTrue(title.bottom <= c1.top)
        assertEquals(16f, (s2.top - s1.bottom).value, 0.5f)
    }
}

