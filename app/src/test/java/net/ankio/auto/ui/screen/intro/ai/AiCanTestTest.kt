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

class AiResolveFormValuesTest {
    private val info = mapOf("apiUri" to "https://api.openai.com", "apiModel" to "gpt-3.5-turbo")

    @org.junit.Test
    fun sameProviderKeepsSavedEndpoint() {
        val saved = AiSavedConfig("ChatGPT", "", "http://10.0.2.2:8000/v1", "qwen")
        org.junit.Assert.assertEquals(saved, resolveFormValues(saved, "ChatGPT", info))
    }

    @org.junit.Test
    fun sameProviderFillsBlanksWithDefaults() {
        val r = resolveFormValues(AiSavedConfig("ChatGPT", "k", "", ""), "ChatGPT", info)
        org.junit.Assert.assertEquals(AiSavedConfig("ChatGPT", "k", "https://api.openai.com", "gpt-3.5-turbo"), r)
    }

    @org.junit.Test
    fun otherProviderUsesDefaultsAndClearsKey() {
        val r = resolveFormValues(AiSavedConfig("DeepSeek", "sk", "https://api.deepseek.com", "deepseek-chat"), "ChatGPT", info)
        org.junit.Assert.assertEquals(AiSavedConfig("ChatGPT", "", "https://api.openai.com", "gpt-3.5-turbo"), r)
    }
}

class VisionReplyTest {
    @org.junit.Test fun redReplyPasses() {
        org.junit.Assert.assertTrue(visionReplyMatches("Red"))
        org.junit.Assert.assertTrue(visionReplyMatches("The image is red."))
        org.junit.Assert.assertTrue(visionReplyMatches("红色"))
    }

    @org.junit.Test fun refusalOrWrongColorFails() {
        org.junit.Assert.assertFalse(visionReplyMatches("I cannot see images that are sent to you"))
        org.junit.Assert.assertFalse(visionReplyMatches("Blue"))
        org.junit.Assert.assertFalse(visionReplyMatches("I'm unable to view the image, but red is a nice color"))
    }
}
