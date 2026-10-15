package net.ankio.auto.xposed

import android.app.Application
import net.ankio.auto.hook.BuildConfig
import net.ankio.auto.http.ModuleScope
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** App 侧使用的作用域常量必须与实际注册的钩子保持一致 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ModuleScopeTest {
    @Test fun scopeConstantsMatchRegisteredHookers() {
        val hooked = XposedModule.get().map { it.packageName }
            .filter { it != ModuleScope.ANDROID && it != BuildConfig.APPLICATION_ID }
            .toSet()
        assertEquals(hooked, ModuleScope.HOOKED_APPS)
    }
}
