package net.ankio.auto.ui.screen.home.home

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.ui.screen.common.DesignTags
import net.ankio.auto.ui.screen.home.HomeTabs
import net.ankio.auto.ui.screen.home.LocalTabSwitcher
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 首页分区标题右侧动作（对齐设计稿「最近自动记录 · 全部」）：有动作才显示，点击经 LocalTabSwitcher 切 Tab */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class HomeSectionActionTest {
    @get:Rule val compose = createComposeRule()

    @Test fun actionSwitchesTabAndIsOptional() {
        val switched = mutableListOf<HomeTabs>()
        compose.setContent {
            TestTheme {
                CompositionLocalProvider(LocalTabSwitcher provides { switched += it }) {
                    val sw = LocalTabSwitcher.current
                    HomeSection("最近自动记录", "全部", { sw(HomeTabs.ORDER) }) {}
                    HomeSection("快捷入口") {}
                }
            }
        }
        compose.onNodeWithTag(DesignTags.sectionAction("最近自动记录")).performClick()
        assertEquals(listOf(HomeTabs.ORDER), switched)
        compose.onAllNodesWithTag(DesignTags.sectionAction("快捷入口")).assertCountEquals(0)
    }
}
