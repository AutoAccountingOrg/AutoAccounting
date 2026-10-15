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

    /** 远程图加载失败时显示的默认图也需着色：着色条件基于“是否加载成功”而非“是否有 URL” */
    @Test fun fallbackTintAppliesUntilRemoteImageLoads() {
        val src = File("src/main/java/net/ankio/auto/ui/screen/common/RemoteIcons.kt").readText()
        assertEquals(true, "fallbackTint.takeIf { !loaded }" in src && "onSuccess = { loaded = true }" in src)
    }
}
