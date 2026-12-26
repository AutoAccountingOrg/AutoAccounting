package net.ankio.auto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Release 开启 R8（不混淆）时，反射/JNI 入口必须被 keep */
class ReleaseShrinkConfigTest {
    private val rules = File("proguard-rules.pro").readText()

    @Test fun releaseMinifiesWithoutObfuscation() {
        val gradle = File("build.gradle.kts").readText()
        assertTrue(gradle.contains("isMinifyEnabled = true") && gradle.contains("isShrinkResources = true"))
        assertTrue(rules.lines().any { it.trim() == "-dontobfuscate" })
    }

    @Test fun xposedEntryIsKept() {
        val entry = File("../hook/src/legacy/assets/xposed_init").readText().trim()
        assertEquals(entry, File("../hook/src/modern/resources/META-INF/xposed/java_init.list").readText().trim())
        val kept = Regex("""-keep class ([\w.]+)\.\*\* \{ \*; \}""").findAll(rules).map { it.groupValues[1] + "." }.toList()
        assertTrue("$entry not kept by $kept", kept.any { entry.startsWith(it) })
    }

    @Test fun jniAndReflectionLibrariesAreKept() {
        listOf("com.shiqi.quickjs", "com.equationl.ncnnandroidppocr", "io.ktor", "io.netty", "org.ezbook", "com.tencent.mmkv")
            .forEach { assertTrue(it, rules.contains("-keep class $it.**")) }
    }
}
