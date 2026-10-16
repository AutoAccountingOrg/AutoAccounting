package org.ezbook.server.tools

import org.junit.Assert.assertEquals
import org.junit.Test

class PickRuleCategoryTest {
    @Test fun keepsRecognizedCategoryWhenRuleEmpty() =
        assertEquals("餐饮", pickRuleCategory("", "餐饮"))
    @Test fun keepsRecognizedCategoryWhenRuleIsOther() {
        assertEquals("餐饮", pickRuleCategory("其他", "餐饮"))
        assertEquals("餐饮", pickRuleCategory("其它", "餐饮"))
    }
    @Test fun userRuleWins() = assertEquals("交通", pickRuleCategory("交通", "餐饮"))
    @Test fun defaultsToOther() {
        assertEquals("其他", pickRuleCategory("", ""))
        assertEquals("其他", pickRuleCategory(" ", "其它"))
    }
}
