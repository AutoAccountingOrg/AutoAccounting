package net.ankio.auto.ui.screen.prefs

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
class BackupStatusScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun neverBackedUpAndButtons() {
        val log = mutableListOf<String>()
        compose.setContent { TestTheme { BackupStatusCard(0, webdav = false, onLocal = { log += "l" }, onNow = { log += "n" }) } }
        compose.onNodeWithText("No backup yet", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(BackupStatusTags.LOCAL).performClick()
        compose.onNodeWithTag(BackupStatusTags.NOW).performClick()
        assertEquals(listOf("l", "n"), log)
    }

    @Test fun webdavLastBackup() {
        compose.setContent { TestTheme { BackupStatusCard(1_700_000_000_000, webdav = true, onLocal = {}, onNow = {}) } }
        compose.onNodeWithText("WebDAV", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Last backup", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test fun refreshesWhenTimeChanges() {
        var t by androidx.compose.runtime.mutableLongStateOf(0L)
        compose.setContent { TestTheme { BackupStatusCard(t, webdav = false, onLocal = {}, onNow = {}) } }
        compose.onNodeWithText("No backup yet", useUnmergedTree = true).assertExists()
        compose.runOnIdle { t = 1_700_000_000_000 }
        compose.onNodeWithText("Last backup", substring = true, useUnmergedTree = true).assertExists()
    }
}
