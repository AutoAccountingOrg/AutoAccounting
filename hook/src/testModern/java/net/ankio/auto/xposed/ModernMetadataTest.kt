package net.ankio.auto.xposed

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 新版框架只读 META-INF/xposed，写错了不会有任何报错，模块直接不加载 */
class ModernMetadataTest {
    private fun lines(name: String) =
        javaClass.classLoader!!.getResource("META-INF/xposed/$name")!!.readText().trim().lines()

    @Test fun entryClassIsAModernModule() {
        val entry = Class.forName(lines("java_init.list").single())
        assertTrue(io.github.libxposed.api.XposedModule::class.java.isAssignableFrom(entry))
        entry.getConstructor().newInstance()
    }

    /** 新版用 system 表示系统进程 */
    @Test fun scopeMatchesRegisteredHookers() {
        val hooked = XposedModule.get().map { if (it.packageName == "android") "system" else it.packageName }
        assertEquals(hooked.toSet(), lines("scope.list").toSet())
    }
}
