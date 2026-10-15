package net.ankio.auto.ui.screen.common

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import net.ankio.auto.testing.TestTheme
import net.ankio.theme.LocalUiMode
import net.ankio.theme.UiMode
import net.ankio.theme.settings.ThemeSectionHeader
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SectionHeaderIndentScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun leftOf(mode: UiMode): Float {
        compose.setContent {
            TestTheme { CompositionLocalProvider(LocalUiMode provides mode) { ThemeSectionHeader("Header") } }
        }
        return compose.onNodeWithText("Header").getUnclippedBoundsInRoot().left.value
    }

    /** 分组标题不贴边：起点 ≥ 16dp（与卡片内容对齐） */
    @Test fun miuixHeaderIsIndented() = assertTrue(leftOf(UiMode.Miuix) >= 16f)

    @Test fun materialHeaderIsIndented() = assertTrue(leftOf(UiMode.Material) >= 16f)
}
