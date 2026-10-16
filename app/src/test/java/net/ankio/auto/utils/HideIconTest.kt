package net.ankio.auto.utils

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.testing.TestApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class HideIconTest {
    private val app: TestApp = ApplicationProvider.getApplicationContext()

    @Test fun aliasIsTheLauncherEntryAndToggles() {
        PrefManager.useForTest(app.getSharedPreferences("h", Context.MODE_PRIVATE))
        val pm = app.packageManager
        val alias = ComponentName(app.packageName, "net.ankio.auto.LauncherAlias")
        val launch = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(app.packageName)
        val acts = pm.queryIntentActivities(launch, 0).map { it.activityInfo.name }
        assertTrue("launcher entry must be alias: $acts", acts.contains("net.ankio.auto.LauncherAlias"))

        PrefManager.hideIcon = true
        assertTrue(PrefManager.hideIcon)
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_DISABLED, pm.getComponentEnabledSetting(alias))
        PrefManager.hideIcon = false
        assertEquals(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, pm.getComponentEnabledSetting(alias))
    }
}
