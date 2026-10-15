package net.ankio.auto.ui.screen.common

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** default_cate 是白色字形：只能经 CategoryUrlIcon（无 URL 时着色）使用 */
class CategoryIconContrastTest {
    @Test fun defaultCategoryIconOnlyViaTintedHelper() {
        val offenders = File("src/main/java").walkTopDown().filter { it.extension == "kt" }
            .filter { f -> f.readLines().any { "R.drawable.default_cate" in it && "fallbackTint" !in it } }
            .map { it.name }.toList()
        assertEquals(emptyList<String>(), offenders)
    }
}
