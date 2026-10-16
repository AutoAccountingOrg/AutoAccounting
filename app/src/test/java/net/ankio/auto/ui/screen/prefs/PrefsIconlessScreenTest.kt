package net.ankio.auto.ui.screen.prefs

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import net.ankio.auto.testing.TestTheme
import net.ankio.theme.settings.LocalSettingIcons
import net.ankio.theme.settings.SettingCard
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 二级设置页（设计稿 9/10）：行不显示左侧图标 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PrefsIconlessScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun iconHiddenWhenDisabled() {
        compose.setContent {
            TestTheme {
                CompositionLocalProvider(LocalSettingIcons provides false) {
                    SettingCard(icon = { Box(Modifier.testTag("icon")) }, title = "Row")
                }
            }
        }
        compose.onNodeWithText("Row").assertExists()
        compose.onNodeWithTag("icon", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test fun iconShownByDefault() {
        compose.setContent { TestTheme { SettingCard(icon = { Box(Modifier.testTag("icon")) }, title = "Row") } }
        compose.onNodeWithTag("icon", useUnmergedTree = true).assertExists()
    }
}
