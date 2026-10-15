package net.ankio.auto.ui.screen.mapping

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import net.ankio.auto.ui.screen.common.BackTopBarTags
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.theme.AppSettings
import net.ankio.theme.AutoTheme
import net.ankio.theme.ColorMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class MappingScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun assetTabHiddenWithoutAssetManage() {
        assertEquals(listOf(MappingTab.Category, MappingTab.CategoryRule), MappingTab.available(false))
        assertEquals(MappingTab.entries, MappingTab.available(true))
    }

    @Test fun tabsSwitchContentAndEmbeddedListHidesItsTitle() {
        compose.setContent {
            AutoTheme(AppSettings(ColorMode.LIGHT, 0)) {
                MappingScreen(MappingTab.entries, MappingTab.Asset, onBack = {}) { t ->
                    ListPage("inner", onBack = {}) { Box(Modifier.testTag("body:${t.name}")) }
                }
            }
        }
        compose.onNodeWithTag("body:Asset").assertExists()
        // 只有映射页自己的顶栏（内嵌列表不再显示返回 + 标题）
        compose.onAllNodesWithTag(BackTopBarTags.TITLE).assertCountEquals(1)
        compose.onNodeWithTag(MappingTags.tab(MappingTab.CategoryRule)).performClick()
        compose.onNodeWithTag("body:CategoryRule").assertExists()
    }
}
