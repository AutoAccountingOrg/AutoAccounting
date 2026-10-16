package org.ezbook.server.server

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.server.testing.handleRequest
import io.ktor.server.testing.setBody
import io.ktor.server.testing.withTestApplication
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.ezbook.server.constant.Setting
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** /ai 路由：参数落库、提供商切换、请求成功/失败、SSE 流 */
class AiApiRoutesTest : RouteTestBase() {
    private val mock = MockWebServer()

    @Before fun startMock() = mock.start()
    @After fun stopMock() = mock.shutdown()

    private val uri get() = mock.url("/").toString().trimEnd('/')
    private fun setting(key: String) = runBlocking { db.settingDao().query(key)?.value }

    @Test fun providersAndInfo() {
        val names = get("/ai/providers").ok().getAsJsonArray("data").map { it.asString }
        assertTrue(names.toString(), names.contains("ChatGPT") && names.contains("Gemini"))
        val info = get("/ai/info?provider=DeepSeek").ok().getAsJsonObject("data")
        assertEquals("DeepSeek", setting(Setting.API_PROVIDER))
        assertTrue(info.toString(), info.has("apiUri"))
    }

    @Test fun requestPersistsSettingsAndReturnsContent() {
        mock.enqueue(MockResponse().setHeader("Content-Type", "application/json")
            .setBody("""{"choices":[{"message":{"role":"assistant","content":"OK-42"}}]}"""))
        val r = post("/ai/request",
            """{"provider":"ChatGPT","apiKey":"","apiUri":"$uri","model":"gpt-x","system":"S","user":"U"}""").ok()
        assertEquals("OK-42", r.get("data").asString)
        assertEquals("", setting(Setting.API_KEY))  // 显式空密钥也保存
        assertEquals("gpt-x", setting(Setting.API_MODEL))
        assertEquals("ChatGPT", setting(Setting.API_PROVIDER))
        val body = mock.takeRequest().body.readUtf8()
        assertTrue(body, body.contains("gpt-x") && body.contains("\"S\"") && body.contains("\"U\""))

        mock.enqueue(MockResponse().setResponseCode(500).setBody("""{"error":{"message":"boom"}}"""))
        val e = post("/ai/request", """{"provider":"ChatGPT","system":"S","user":"U"}""")
        assertEquals(500, e.get("code").asInt)
        assertTrue(e.toString(), e.get("msg").asString.contains("boom"))
    }

    @Test fun modelsList() {
        mock.enqueue(MockResponse().setHeader("Content-Type", "application/json")
            .setBody("""{"data":[{"id":"m-a"},{"id":"m-b"}]}"""))
        val list = post("/ai/models", """{"provider":"ChatGPT","apiKey":"k","apiUri":"$uri"}""").ok()
            .getAsJsonArray("data").map { it.asString }
        assertEquals(listOf("m-a", "m-b"), list)
        assertEquals("k", setting(Setting.API_KEY))
    }

    @Test fun streamEmitsStartChunksDoneAndErrors() {
        mock.enqueue(MockResponse().setHeader("Content-Type", "text/event-stream")
            .setBody("data: {\"choices\":[{\"delta\":{\"content\":\"你\"}}]}\n\ndata: {\"choices\":[{\"delta\":{\"content\":\"好\"}}]}\n\ndata: [DONE]\n\n"))
        mock.enqueue(MockResponse().setResponseCode(401).setBody("""{"error":{"message":"bad key"}}"""))
        val base = uri
        withTestApplication({ module(app) }) {
            fun stream() = handleRequest(HttpMethod.Post, "/ai/request/stream") {
                addHeader(HttpHeaders.ContentType, "application/json; charset=utf-8")
                setBody("""{"provider":"ChatGPT","apiUri":"$base","apiKey":"k","model":"m","system":"s","user":"u"}""")
            }.response.content.orEmpty()
            val ok = stream()
            assertTrue(ok, ok.startsWith("data: [START]") && ok.contains("data: 你") && ok.contains("data: 好") && ok.trimEnd().endsWith("data: [DONE]"))
            val bad = stream()
            assertTrue(bad, bad.contains("event: error") && bad.contains("bad key"))
        }
    }
}
