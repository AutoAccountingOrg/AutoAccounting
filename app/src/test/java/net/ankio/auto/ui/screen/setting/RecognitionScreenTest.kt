package net.ankio.auto.ui.screen.setting

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import net.ankio.auto.ui.screen.home.HomeTabs
import net.ankio.theme.AutoTheme
import net.ankio.theme.AppSettings
import net.ankio.theme.ColorMode
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RecognitionScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun bottomNavHasThreeTabs() {
        assertEquals(listOf(HomeTabs.HOME, HomeTabs.ORDER, HomeTabs.SETTING), HomeTabs.entries)
    }

    @Test fun entriesOpenDataAndRules() {
        val opened = mutableListOf<RecognitionEntry>()
        var back = 0
        compose.setContent {
            AutoTheme(AppSettings(ColorMode.LIGHT, 0)) { RecognitionScreen(onBack = { back++ }) { opened += it } }
        }
        RecognitionEntry.entries.forEach { compose.onNodeWithTag(RecognitionTags.entry(it)).performClick() }
        assertEquals(RecognitionEntry.entries, opened)
        // 设计稿子页顶栏：返回箭头 + 左对齐标题
        compose.onNodeWithTag(net.ankio.auto.ui.screen.common.BackTopBarTags.BACK).performClick()
        assertEquals(1, back)
        val title = compose.onNodeWithTag(net.ankio.auto.ui.screen.common.BackTopBarTags.TITLE).getUnclippedBoundsInRoot()
        val first = compose.onNodeWithTag(RecognitionTags.entry(RecognitionEntry.Data)).getUnclippedBoundsInRoot()
        org.junit.Assert.assertTrue(title.bottom <= first.top)
    }
}
