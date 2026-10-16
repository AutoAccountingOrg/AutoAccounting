package net.ankio.auto.ai

import kotlinx.coroutines.runBlocking
import net.ankio.auto.testing.AppServerTestBase
import net.ankio.auto.testing.TestApp
import okhttp3.mockwebserver.MockResponse
import org.ezbook.server.constant.Setting
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AI 正则规则生成：经真实本地服务 → AI 提供商（桩），验证提示词拼装与代码块清理 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class RegexRuleToolTest : AppServerTestBase() {
    private fun ai(content: String) = license.enqueue(MockResponse().setHeader("Content-Type", "application/json")
        .setBody("""{"choices":[{"message":{"role":"assistant","content":${com.google.gson.Gson().toJson(content)}}}]}"""))

    private fun configure() = runBlocking {
        db.settingDao().set(Setting.API_PROVIDER, "ChatGPT")
        db.settingDao().set(Setting.API_URI, license.url("/").toString().trimEnd('/'))
        db.settingDao().set(Setting.API_KEY, "k")
        db.settingDao().set(Setting.API_MODEL, "m")
    }

    @Test fun generatesRuleAndStripsMarkdownFence() {
        configure()
        ai("```json\n{\"name\":\"美团\",\"regex\":\"金额：(\\\\d+)\",\"money\":\"$1\"}\n```")
        val r = drive { RegexRuleTool.generateRegexRule("金额：12元", existingRegex = "old.*") }!!
        assertEquals("美团", r.get("name").asString)
        assertEquals("$1", r.get("money").asString)
        val body = license.takeRequest().body.readUtf8()
        assertTrue(body, body.contains("金额：12元") && body.contains("现有正则") && body.contains("old.*"))
    }

    @Test fun blankInputAndGarbageReturnNull() {
        configure()
        assertNull(drive { RegexRuleTool.generateRegexRule("  ") })
        assertEquals("no AI call for blank input", 0, license.requestCount)
        ai("not json at all")
        assertNull(drive { RegexRuleTool.generateRegexRule("data") })
    }
}
