package net.ankio.auto.ui.screen.common

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.width
import net.ankio.auto.testing.TestTheme
import net.ankio.theme.LocalUiMode
import net.ankio.theme.UiMode
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class, qualifiers = "w411dp-h891dp")
class FilterDropdownPopupScreenTest {
    @get:Rule val compose = createComposeRule()

    /** Material 下拉弹窗按内容收缩宽度，不再撑满整屏 */
    @Test fun materialPopupWrapsContentWidth() {
        compose.setContent {
            CompositionLocalProvider(LocalUiMode provides UiMode.Material) {
                TestTheme {
                    CompositionLocalProvider(LocalUiMode provides UiMode.Material) {
                        Box(Modifier.fillMaxSize()) { FilterDropdown("Pick", listOf("All" to 0, "Phone Services" to 1), { _, _ -> }) }
                    }
                }
            }
        }
        compose.onNodeWithText("Pick").performClick()
        compose.waitForIdle()
        val w = compose.onNodeWithText("Phone Services").getUnclippedBoundsInRoot().width
        assertTrue("item width $w", w.value <= 320f)
    }
}
