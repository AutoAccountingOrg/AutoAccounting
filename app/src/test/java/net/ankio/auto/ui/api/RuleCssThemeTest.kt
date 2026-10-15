package net.ankio.auto.ui.api

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** 规则编辑页 CodeMirror 最终生效的样式必须跟随主题变量（深色模式） */
class RuleCssThemeTest {
    @Test fun codeMirrorUsesThemeVariables() {
        val css = File("src/main/assets/rule/rule.css").readText()
        val last = Regex("""\.CodeMirror \{([^}]*)\}""").findAll(css).last().groupValues[1]
        assertTrue(last, "var(--color-surface-variant" in last && "var(--color-text" in last)
    }
}
