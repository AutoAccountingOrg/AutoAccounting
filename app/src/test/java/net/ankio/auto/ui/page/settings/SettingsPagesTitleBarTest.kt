package net.ankio.auto.ui.page.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** 设置子页都应带标题栏+返回：PrefsPage（PrefsScreen）或显式 ListPage/带 onBack 的 Screen */
class SettingsPagesTitleBarTest {
    @Test fun everySettingsSubPageHasTitleBar() {
        val missing = File("src/main/java/net/ankio/auto/ui/page/settings").listFiles()!!
            .filter { it.extension == "kt" }
            .filterNot { f -> f.readText().let { ": PrefsPage()" in it || "ListPage(" in it || "onBack" in it || "navigateUp" in it } }
            .map { it.name }
        assertEquals(emptyList<String>(), missing)
    }
}
