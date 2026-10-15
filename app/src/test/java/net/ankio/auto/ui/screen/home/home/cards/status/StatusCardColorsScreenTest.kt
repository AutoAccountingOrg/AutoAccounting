package net.ankio.auto.ui.screen.home.home.cards.status

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import net.ankio.theme.AnkioTheme
import net.ankio.theme.AppSettings
import net.ankio.theme.AutoTheme
import net.ankio.theme.ColorMode
import net.ankio.theme.ThemeSettings
import net.ankio.theme.compat.ThemeColorScheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class StatusCardColorsScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun contrast(a: Color, b: Color): Float {
        val (l1, l2) = listOf(a.luminance(), b.luminance()).sortedDescending()
        return (l1 + 0.05f) / (l2 + 0.05f)
    }

    /** “工作中”状态卡文字与底色在各颜色模式下对比度 ≥ 3.0（WCAG AA 大号文字；标题为 title3） */
    @Test fun activeCardTextHasReadableContrast() {
        val modes = listOf(ColorMode.LIGHT, ColorMode.DARK, ColorMode.MONET_LIGHT, ColorMode.MONET_DARK)
        val schemes = mutableMapOf<ColorMode, ThemeColorScheme>()
        val iState = androidx.compose.runtime.mutableStateOf(0)
        ThemeSettings.init(ApplicationProvider.getApplicationContext())
        compose.setContent {
            val m = modes[iState.value]
            AutoTheme(appSettings = AppSettings(m, keyColor = 0xFF3482FF.toInt())) { schemes[m] = AnkioTheme.colorScheme }
        }
        for (k in modes.indices) { iState.value = k; compose.waitForIdle() }
        modes.forEach { m ->
            val (bg, fg) = statusCardColors(true, schemes.getValue(m))
            val c = contrast(bg, fg)
            // 设计稿深色强调色 #5B92FF + 白字 ≈ 3.0（浮点误差容差 0.01）
            assertTrue("$m contrast $c", c >= 2.99f)
        }
    }
}
