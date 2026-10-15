package net.ankio.auto.ui.screen.intro.permission

import android.app.Application
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import net.ankio.auto.R
import net.ankio.theme.AppSettings
import net.ankio.theme.AutoTheme
import net.ankio.theme.ColorMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PermissionScreenTest {
    @get:Rule val compose = createComposeRule()

    /** 权限页随所选模式展示模式标签、完成进度与每项状态胶囊 */
    @Test fun headerShowsModeProgressAndStates() {
        val perms = listOf(
            PermItem(mutableStateOf(true), Icons.Filled.Notifications, R.string.auth_title, R.string.auth_subtitle),
            PermItem(mutableStateOf(false), Icons.Filled.Notifications, R.string.auth_title, R.string.auth_subtitle),
            PermItem(mutableStateOf(false), Icons.Filled.Notifications, R.string.auth_title, R.string.auth_subtitle, isRequired = false),
        )
        compose.setContent {
            AutoTheme(AppSettings(ColorMode.LIGHT, 0)) {
                PermissionScreenContent("Ocr", perms, -1, {}, {}, {}, {})
            }
        }
        compose.onNodeWithTag(PermissionTags.MODE, useUnmergedTree = true).assertTextEquals("OCR mode")
        compose.onNodeWithTag(PermissionTags.PROGRESS, useUnmergedTree = true).assertTextEquals("1 / 3 done")
        compose.onNodeWithTag(PermissionTags.state(0), useUnmergedTree = true).assertTextEquals("Granted")
        compose.onNodeWithTag(PermissionTags.state(1), useUnmergedTree = true).assertTextEquals("Required")
    }
}
