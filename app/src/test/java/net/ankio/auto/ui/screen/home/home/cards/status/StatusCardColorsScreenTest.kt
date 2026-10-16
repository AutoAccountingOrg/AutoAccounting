package net.ankio.auto.ui.screen.home.home.cards.status

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import net.ankio.auto.ui.screen.home.home.cards.month.MonthlyCardContent
import net.ankio.auto.ui.screen.home.home.cards.month.MonthlyCardTags
import net.ankio.theme.AppSettings
import net.ankio.theme.AutoTheme
import net.ankio.theme.ColorMode
import net.ankio.theme.DesignPalette
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag

/** 首页状态卡 + 本月卡（设计稿样式） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class StatusCardColorsScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun dotIsGreenWhenRunningOrangeWhenInactive() {
        assertEquals(DesignPalette.light.success, statusDotColor(true, DesignPalette.light))
        assertEquals(DesignPalette.dark.warning, statusDotColor(false, DesignPalette.dark))
    }

    @Test fun statusPrecedence() {
        assertEquals(HomeStatus.RUNNING, homeStatus(isActive = true, missingOverlay = false))
        assertEquals(HomeStatus.MISSING_PERMISSION, homeStatus(isActive = true, missingOverlay = true))
        assertEquals(HomeStatus.INACTIVE, homeStatus(isActive = false, missingOverlay = true))
    }

    @Test fun missingOverlayWarnsAndFixes() {
        var fixed = 0
        compose.setContent {
            AutoTheme(AppSettings(ColorMode.LIGHT, 0)) {
                StatusCardContent(true, "2.6.0", "ocr", false, "v2026.03", "2026-03-16", "Stable",
                    onCheckAppUpdate = {}, onCheckRuleUpdate = {}, missingOverlay = true, onFix = { fixed++ })
            }
        }
        compose.onNodeWithText("Permission missing").assertExists()
        compose.onNodeWithText("Overlay permission missing · tap to fix").assertExists()
        compose.onNodeWithTag(StatusCardTags.STATUS).performClick()
        assertEquals(1, fixed)
    }

    @Test fun versionRowsCheckUpdates() {
        val events = mutableListOf<String>()
        compose.setContent {
            AutoTheme(AppSettings(ColorMode.LIGHT, 0)) {
                StatusCardContent(true, "2.6.0", "xposed", false, "v2026.03", "2026-03-16", "Stable",
                    onCheckAppUpdate = { events += "app" }, onCheckRuleUpdate = { events += "rule" })
            }
        }
        compose.onNodeWithTag(StatusCardTags.APP).performClick()
        compose.onNodeWithTag(StatusCardTags.RULE).performClick()
        assertEquals(listOf("app", "rule"), events)
    }

    @Test fun monthlyCardShowsBigExpenseAndPills() {
        val events = mutableListOf<String>()
        compose.setContent {
            AutoTheme(AppSettings(ColorMode.DARK, 0)) {
                MonthlyCardContent("8.00", "3.50", "4.50", showAiButton = false, showSyncButton = true,
                    onTogglePrivacy = { events += "privacy" }, onNavigateToAiSummary = { events += "ai" },
                    onNavigateToStatistics = { events += "stats" }, onSyncBills = { events += "sync" })
            }
        }
        compose.onNodeWithText("¥3.50").assertExists()
        compose.onAllNodesWithTag(MonthlyCardTags.AI).assertCountEquals(0)
        compose.onNodeWithTag(MonthlyCardTags.STATS).performClick()
        compose.onNodeWithTag(MonthlyCardTags.SYNC).performClick()
        compose.onNodeWithTag(MonthlyCardTags.CARD).performClick()
        assertEquals(listOf("stats", "sync", "privacy"), events)
    }
}
