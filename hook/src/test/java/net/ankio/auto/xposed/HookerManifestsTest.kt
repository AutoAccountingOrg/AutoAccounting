package net.ankio.auto.xposed

import android.app.Application
import android.content.res.Configuration
import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.xposed.core.api.HookerManifest
import net.ankio.auto.xposed.core.ui.ColorUtils
import net.ankio.auto.xposed.core.utils.AppRuntime
import net.ankio.auto.xposed.core.utils.VersionUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 所有注册的 Hook 清单的基本约束，以及版本门槛判断 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class HookerManifestsTest {
    private val manifests = XposedModule.get()

    @Test fun manifestsAreWellFormed() {
        assertEquals("包名不可重复", manifests.size, manifests.map { it.packageName }.toSet().size)
        manifests.forEach { m ->
            assertTrue(m.javaClass.simpleName, m.packageName.isNotBlank() && m.appName.isNotBlank())
            assertTrue(m.javaClass.simpleName, m.minVersion >= 0)
            // 系统进程（android）没有 Application 类，其余必须声明
            assertTrue(m.javaClass.simpleName, m.systemApp || m.applicationName.isNotBlank())
        }
    }

    /** 除蓝牙（仅在 hookLoadPackage 中初始化通用 Hook）外，每个清单都有部分 Hook 或需查找的类 */
    @Test fun eachManifestHooksSomething() {
        manifests.filter { it.packageName != "com.android.bluetooth" }
            .forEach { m -> assertTrue(m.javaClass.simpleName, m.partHookers.isNotEmpty() || m.rules.isNotEmpty()) }
    }

    @Test fun systemManifestsDeclareSystemFlag() {
        assertTrue(manifests.first { it.packageName == "android" }.systemApp)
        assertFalse(manifests.first { it.packageName == "com.tencent.mm" }.systemApp)
    }

    private fun stub(min: Long) = object : HookerManifest() {
        override val packageName = "net.ankio.test"
        override val appName = "test"
        override fun hookLoadPackage() {}
        override var partHookers: MutableList<net.ankio.auto.xposed.core.api.PartHooker> = mutableListOf()
        override var rules: MutableList<net.ankio.xposed.lib.dex.model.Clazz> = mutableListOf()
    }.apply { minVersion = min }

    @Test fun versionCheckHonoursMinVersion() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        AppRuntime.init(app, javaClass.classLoader!!, stub(0))
        val (code, _) = VersionUtils.version()
        assertTrue(VersionUtils.check(stub(0)))
        assertTrue(VersionUtils.check(stub(code)))
        assertFalse(VersionUtils.check(stub(code + 1)))
    }

    @Test fun colorUtilsFollowNightMode() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        fun ctx(night: Int) = app.createConfigurationContext(Configuration(app.resources.configuration).apply {
            uiMode = (uiMode and Configuration.UI_MODE_NIGHT_MASK.inv()) or night
        })
        val c = ColorUtils()
        val light = ctx(Configuration.UI_MODE_NIGHT_NO); val dark = ctx(Configuration.UI_MODE_NIGHT_YES)
        assertFalse(c.isDarkMode(light)); assertTrue(c.isDarkMode(dark))
        assertNotEquals(c.getMainColor(light), c.getMainColor(dark))
        assertEquals(0xFFFFFFFF.toInt(), c.getBackgroundColor(light))
        assertEquals(0xFF2E2E2E.toInt(), c.getBackgroundColor(dark))
    }
}
