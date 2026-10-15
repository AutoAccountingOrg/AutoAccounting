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
        val bad = offenders(Regex("""^import net\.ankio\.auto\.xposed\.""")).filterNot { it.startsWith("net/ankio/auto/xposed/") }
        assertTrue("app must not depend on xposed code: $bad", bad.isEmpty())
    }

    @Test
    fun noMaterialAppCompatOrRikkaImports() {
        val bad = offenders(Regex("""^import (com\.google\.android\.material|androidx\.appcompat|rikka)\."""))
        assertTrue("View-based UI libraries are gone from app: $bad", bad.isEmpty())
    }
}
