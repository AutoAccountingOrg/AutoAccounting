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

    /** LSPosed 推荐作用域须覆盖所有注册的 Hook 包 */
    @Test fun xposedScopeArrayCoversAllHookedApps() {
        val ctx = androidx.test.core.app.ApplicationProvider.getApplicationContext<android.content.Context>()
        val scope = ctx.resources.getStringArray(net.ankio.auto.hook.R.array.xposed_scope).toSet()
        // 系统进程在 Vector 2.2 里叫 system，只写 android 不会加载
        val missing = (XposedModule.get().map { it.packageName } + "system").filter { it !in scope }
        assertEquals(emptyList<String>(), missing)
    }
}
