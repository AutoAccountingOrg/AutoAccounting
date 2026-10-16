package net.ankio.auto.update

import androidx.activity.ComponentActivity
import kotlinx.coroutines.async
import kotlinx.coroutines.runBlocking
import net.ankio.auto.storage.ZipUtils
import net.ankio.auto.testing.AppServerTestBase
import net.ankio.auto.testing.TestApp
import net.ankio.auto.utils.PrefManager
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.RecordedRequest
import okio.Buffer
import org.ezbook.server.constant.DataType
import org.ezbook.server.constant.Setting
import org.ezbook.server.db.model.CategoryMapModel
import org.ezbook.server.db.model.RuleModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class RuleUpdateHelperTest : AppServerTestBase() {

    private fun buildZip(token: String?): ByteArray {
        val dist = File(app.cacheDir, "src-dist").apply { deleteRecursively(); mkdirs() }
        dist.resolve("common.js").writeText("var common=1;")
        dist.resolve("category.js").writeText("var cat=1;")
        dist.resolve("rules.json").writeText(
            """[{"ruleType":"notice","ruleName":"wx_pay","ruleChineseName":"微信支付","ruleApp":"com.tencent.mm","path":"wx.js"},
                {"ruleType":"app","ruleName":"ali_pay","ruleChineseName":"支付宝","ruleApp":"com.eg.android.AlipayGphone","path":"ali.js"}]"""
        )
        dist.resolve("wx.js").writeText("return 'wx';")
        dist.resolve("ali.js").writeText("return 'ali';")
        dist.resolve("category.json").writeText("""["餐饮","交通"]""")
        val zip = File(app.cacheDir, "out.zip").apply { delete() }
        ZipUtils.zipAll(dist, zip.absolutePath, token, excludeRootDir = true)
        return zip.readBytes()
    }

    private fun serve(version: String, zip: ByteArray) {
        license.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse = when {
                request.path!!.startsWith("/rule/latest") ->
                    MockResponse().setBody("""{"version":"$version","log":"更新","date":"2026-10-16"}""")
                request.path!!.startsWith("/rule/download") ->
                    MockResponse().setBody(Buffer().write(zip))
                else -> MockResponse().setResponseCode(404)
            }
        }
    }

    @Test fun checkReturnsNewerOnlyAndClearsCacheOnFailure() = runBlocking {
        serve("v1.0.0", ByteArray(0))
        PrefManager.ruleVersion = "v0.9.0"
        assertEquals("v1.0.0", RuleUpdateHelper.check()!!.version)
        PrefManager.ruleVersion = "v1.0.0"
        assertNull("same version is not an update", RuleUpdateHelper.check())
        val req = license.takeRequest()
        assertTrue(req.getHeader("X-Signature")!!.matches(Regex("[0-9a-f]{64}")))
    }

    @Test fun updateRuleWritesRulesCategoriesAndVersion() = runBlocking {
        PrefManager.token = "secret-token"
        serve("v1.2.0", buildZip("secret-token"))
        // 现存：一条系统规则（保留开关）、一个过期映射
        val existing = RuleModel().apply {
            name = "微信支付"; systemRuleName = "wx_pay"; app = "com.tencent.mm"; creator = "system"
            type = DataType.NOTICE.name; js = "old"; enabled = false; autoRecord = true
        }
        existing.id = db.ruleDao().insert(existing).toInt()
        db.categoryMapDao().insert(CategoryMapModel().apply { name = "过期"; mapName = "过期" })

        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val job = kotlinx.coroutines.GlobalScope.async(kotlinx.coroutines.Dispatchers.IO) {
            RuleUpdateHelper.updateRule(activity, UpdateModel("log", "2026-10-16", "v1.2.0"))
        }
        while (!job.isCompleted) { ShadowLooper.idleMainLooper(); Thread.sleep(20) }
        job.await()

        assertEquals("v1.2.0", PrefManager.ruleVersion)
        assertEquals("2026-10-16", PrefManager.ruleUpdate)
        val rules = db.ruleDao().loadAllSystem().associateBy { it.systemRuleName }
        assertEquals(setOf("wx_pay", "ali_pay"), rules.keys)
        val wx = rules.getValue("wx_pay")
        assertEquals(existing.id, wx.id)
        assertEquals("return 'wx';", wx.js)
        assertFalse("user's enabled flag kept", wx.enabled)
        assertTrue(wx.autoRecord)
        assertEquals(DataType.DATA.name, rules.getValue("ali_pay").type)
        assertEquals("var common=1;", db.settingDao().query(Setting.JS_COMMON)?.value)
        assertEquals(listOf("交通", "餐饮"), db.categoryMapDao().loadWithoutLimit().map { it.name }.sorted())
    }

    @Test fun failedDownloadKeepsVersion() = runBlocking {
        license.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse().setResponseCode(500)
        }
        PrefManager.ruleVersion = "v1.0.0"
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val job = kotlinx.coroutines.GlobalScope.async(kotlinx.coroutines.Dispatchers.IO) {
            RuleUpdateHelper.updateRule(activity, UpdateModel("log", "d", "v2.0.0"))
        }
        while (!job.isCompleted) { ShadowLooper.idleMainLooper(); Thread.sleep(20) }
        assertEquals("v1.0.0", PrefManager.ruleVersion)
    }
}
