package org.ezbook.server.ai.providers

import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OpenAiCompatTest {
    @Test
    fun normalizesTrailingV1AndSlash() {
        assertEquals("http://10.0.2.2:8000", openAiBase("http://10.0.2.2:8000/v1"))
        assertEquals("http://10.0.2.2:8000", openAiBase("http://10.0.2.2:8000/v1/"))
        assertEquals("https://api.openai.com", openAiBase("https://api.openai.com/"))
        assertEquals("https://api.deepseek.com", openAiBase("https://api.deepseek.com"))
    }

    @Test
    fun emptyKeySendsNoAuthorizationHeader() {
        val r = Request.Builder().url("http://localhost/").bearer("").build()
        assertNull(r.header("Authorization"))
        val r2 = Request.Builder().url("http://localhost/").bearer("  ").build()
        assertNull(r2.header("Authorization"))
    }

    @Test
    fun nonEmptyKeySendsBearer() {
        val r = Request.Builder().url("http://localhost/").bearer("sk-1").build()
        assertEquals("Bearer sk-1", r.header("Authorization"))
    }
}
