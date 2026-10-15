package net.ankio.auto.ui.page.settings

import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/** 颜色模式选项会作为右侧值显示，过长会在 Miuix 下折行：限制长度 */
class ColorModeLabelTest {
    @Test fun colorModeLabelsAreShort() {
        val tooLong = listOf("values", "values-zh").flatMap { dir ->
            Regex("""<string name="(color_mode_[a-z_]+)">([^<]*)</string>""")
                .findAll(File("src/main/res/$dir/strings.xml").readText())
                .filter { it.groupValues[2].length > 14 }.map { "$dir/${it.groupValues[1]}=${it.groupValues[2]}" }.toList()
        }
        assertEquals(emptyList<String>(), tooLong)
    }
}
