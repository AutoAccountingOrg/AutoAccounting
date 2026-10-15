package net.ankio.auto.ui.lint

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** App UI must go through the theme module (net.ankio.theme), never Material3 composables directly. */
class ThemeOnlyUiTest {
    private val src = listOf(File("src/main/java"), File("app/src/main/java")).first { it.isDirectory }

    private fun offenders(pattern: Regex) = src.walkTopDown()
        .filter { it.isFile && it.extension == "kt" }
        .filter { f -> f.readLines().any { pattern.containsMatchIn(it) } }
        .map { it.relativeTo(src).path }.toList()

    @Test
    fun noDirectMaterial3Composables() {
        val bad = offenders(Regex("""androidx\.compose\.material3\b"""))
        assertTrue("direct material3 usage: $bad", bad.isEmpty())
    }

    @Test
    fun noMaterialBottomSheet() {
        val bad = offenders(Regex("""com\.google\.android\.material\.bottomsheet"""))
        assertTrue("sheets must use net.ankio.theme.sheet: $bad", bad.isEmpty())
    }

    @Test
    fun appCodeDoesNotImportXposed() {
        val bad = offenders(Regex("""^import net\.ankio\.auto\.xposed\."""))
        assertTrue("app must not depend on xposed code: $bad", bad.isEmpty())
    }

    @Test
    fun noMaterialAppCompatOrRikkaImports() {
        val bad = offenders(Regex("""^import (com\.google\.android\.material|androidx\.appcompat|rikka)\."""))
        assertTrue("View-based UI libraries are gone from app: $bad", bad.isEmpty())
    }

    private val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }

    @Test
    fun noLayoutResources() {
        val layouts = res.listFiles { f -> f.isDirectory && f.name.startsWith("layout") }.orEmpty().map { it.name }
        assertTrue("app UI is pure Compose; found: $layouts", layouts.isEmpty())
    }

    @Test
    fun noLayoutInflation() {
        val bad = offenders(Regex("""LayoutInflater|findViewById|R\.layout\."""))
        assertTrue("layout inflation in app: $bad", bad.isEmpty())
    }

    /** 仅 WebView 无纯 Compose 替代（ThemedWebView 以 AndroidView 承载），允许作为例外 */
    private val viewSubclassAllowList = setOf("net/ankio/auto/ui/screen/common/ThemedWebView.kt")

    @Test
    fun noCustomViewSubclasses() {
        val viewTypes = "View|ViewGroup|\\w*Layout|\\w*WebView|\\w*TextView|\\w*ImageView|\\w*Button|RecyclerView|\\w*Toolbar|SurfaceView"
        val pattern = Regex("""(class|object)\s+\w+[^{=]*:\s*[\w.]*\b($viewTypes)\s*\(""")
        val bad = offenders(pattern) - viewSubclassAllowList
        assertTrue("custom View subclasses in app: $bad", bad.isEmpty())
    }
}
