package net.ankio.auto.ui.screen.common

import android.app.Application
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SelectRowScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsTitleSubtitleSelectionAndClicks() {
        var clicks = 0
        compose.setContent {
            TestTheme {
                androidx.compose.foundation.layout.Column {
                    SheetTitle("Pick")
                    SelectRow("A", Modifier.testTag("a"), subtitle = "sub", selected = true, onClick = { clicks++ })
                    SelectRow("B", Modifier.testTag("b"), divider = false)
                }
            }
        }
        compose.onNodeWithText("Pick").assertExists()
        compose.onNodeWithText("sub", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("a").assertIsSelected().performClick()
        compose.onNodeWithTag("b").assertIsNotSelected()
        assertEquals(1, clicks)
    }
}
