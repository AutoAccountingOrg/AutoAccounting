package org.ezbook.server.tools

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AiRuleNameTest {
    @Test fun usesModelName() = assertEquals("Qwen3-Coder 生成", aiRuleName("ChatGPT", "Qwen3-Coder"))
    @Test fun fallsBackToProvider() = assertEquals("DeepSeek 生成", aiRuleName("DeepSeek", ""))
    @Test fun keepsAiSuffixFormat() = assertTrue(aiRuleName("A", "m").endsWith(" 生成"))
}
