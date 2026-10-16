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
package net.ankio.auto.service.overlay

import android.app.Application
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import net.ankio.auto.R
import net.ankio.auto.testing.TestTheme
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FloatTipScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun bill() = BillInfoModel().apply {
        money = 12.5; type = BillType.Expend; cateName = ""; remark = "Lunch"; accountNameFrom = "Alipay"
    }

    @Test fun modelFormatsByPosition() {
        Locale.setDefault(Locale.US)
        val side = floatTipModel(bill(), TipPosition.LEFT, R.color.danger, showAsset = false)
        assertEquals("12.50", side.money)
        assertEquals("未分类", side.category)
        assertNull(side.asset)
        val top = floatTipModel(bill(), TipPosition.TOP, R.color.danger, showAsset = true)
        assertEquals("¥12.50", top.money)
        assertEquals("Alipay", top.asset)
        assertEquals(TipPosition.RIGHT, TipPosition.of("right"))
        assertEquals(TipPosition.LEFT, TipPosition.of("whatever"))
    }

    @Test fun topShowsCountdownRemarkAssetAndClicks() {
        Locale.setDefault(Locale.US)
        val state = FloatTipState(floatTipModel(bill(), TipPosition.TOP, R.color.danger, true), TipPosition.TOP, 8)
        var clicks = 0; var longs = 0
        compose.setContent { TestTheme { FloatTipContent(state, { clicks++ }, { longs++ }) } }
        compose.onNodeWithTag(FloatTipTags.TIME, useUnmergedTree = true).assertTextEquals("8s")
        compose.onNodeWithTag(FloatTipTags.REMARK, useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Lunch", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(FloatTipTags.ASSET, useUnmergedTree = true).assertExists()
        compose.runOnIdle { state.secondsLeft = 3 }
        compose.onNodeWithTag(FloatTipTags.TIME, useUnmergedTree = true).assertTextEquals("3s")
        compose.onNodeWithTag(FloatTipTags.ROOT).performClick()
        compose.onNodeWithTag(FloatTipTags.ROOT).performTouchInput { longClick() }
        assertEquals(1, clicks); assertEquals(1, longs)
    }

    @Test fun sideShowsMoneyOnlyAndUpdates() {
        Locale.setDefault(Locale.US)
        val state = FloatTipState(floatTipModel(bill(), TipPosition.RIGHT, R.color.danger, true), TipPosition.RIGHT, 8)
        compose.setContent { TestTheme { FloatTipContent(state, {}, {}) } }
        compose.onNodeWithTag(FloatTipTags.MONEY, useUnmergedTree = true).assertTextEquals("12.50")
        compose.onNodeWithTag(FloatTipTags.TIME, useUnmergedTree = true).assertDoesNotExist()
        compose.runOnIdle { state.model = state.model.copy(money = "99.00") }
        compose.onNodeWithTag(FloatTipTags.MONEY, useUnmergedTree = true).assertTextEquals("99.00")
    }
}
