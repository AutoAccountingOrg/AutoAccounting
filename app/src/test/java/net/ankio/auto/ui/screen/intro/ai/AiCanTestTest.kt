package net.ankio.auto.ui.screen.intro.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiCanTestTest {
    @Test
    fun tokenIsOptional() {
        assertTrue(canTestAi("ChatGPT", "qwen"))
        assertFalse(canTestAi("", "qwen"))
        assertFalse(canTestAi("ChatGPT", ""))
    }
}
