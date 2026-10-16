package org.ezbook.server.tools

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.ezbook.server.constant.Setting
import org.ezbook.server.db.model.RuleModel
import org.ezbook.server.db.model.SettingModel
import org.ezbook.server.engine.JsExecutor
import org.ezbook.server.server.AnalysisParams
import org.ezbook.server.server.RouteTestBase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

/** 规则 -> AI 兜底 -> 分类 -> 入库 -> 去重 全流程（JS 引擎以假实现替代） */
class BillServicePipelineTest : RouteTestBase() {
    private val ai = MockWebServer()

    /** 含规则标记的代码返回该账单；分类等其他 JS 返回空对象 */
    private class FakeJs(var bill: String) : JsExecutor() {
        override suspend fun run(code: String, data: String): String =
            if (code.contains("/*RULE_MARK*/") && data.contains("已支付")) bill else "{}"
    }

    private val js = FakeJs("")

    private fun set(key: String, v: String) = runBlocking {
        db.settingDao().insert(SettingModel().apply { this.key = key; value = v })
    }

    @Before fun aiOn() {
        // 队列为空时立即返回 404，避免被意外的 AI 请求阻塞
        (ai.dispatcher as okhttp3.mockwebserver.QueueDispatcher).setFailFast(true)
        ai.start()
        set(Setting.FEATURE_AI_AVAILABLE, "true")
        set(Setting.AI_BILL_RECOGNITION, "true")
        set(Setting.AI_CATEGORY_RECOGNITION, "false")
        set(Setting.API_PROVIDER, "ChatGPT")
        set(Setting.API_URI, ai.url("/v1").toString())
        set(Setting.API_KEY, "")
        set(Setting.API_MODEL, "m")
        runBlocking {
            db.ruleDao().insert(RuleModel().apply {
                app = "com.tencent.mm"; type = "NOTICE"; name = "微信支付"; systemRuleName = "rule_1"
                js = "/*RULE_MARK*/"; creator = "system"; enabled = true
            })
        }
    }

    @After fun stopAi() = ai.shutdown()

    private fun analyze(pkg: String, data: String) = runBlocking {
        BillService(db, jsExecutor = js).analyze(AnalysisParams(pkg, "NOTICE", false, data), app)
    }

    private val now get() = System.currentTimeMillis()

    @Test fun ruleMatchSavesBillWithoutCallingAi() {
        js.bill = """{"type":"Expend","money":23.4,"shopName":"星巴克","channel":"微信","time":$now}"""
        val r = analyze("com.tencent.mm", """{"title":"微信支付","text":"已支付¥23.40","t":$now}""")
        assertEquals(200, r.code)
        val bill = r.data!!.billInfoModel
        assertEquals(23.4, bill.money, 0.0)
        assertEquals("星巴克", bill.shopName)
        assertEquals(0, ai.requestCount)
        assertEquals(1, runBlocking { db.billInfoDao().getBillsByTimeRange(0, Long.MAX_VALUE) }.size)
        // 原始数据被记录且标记命中
        val data = runBlocking { db.dataDao().load(10, 0, "", null, null, null) }.single()
        assertEquals(true, data.match)
    }

    @Test fun repeatedRawDataIsSkipped() {
        js.bill = """{"type":"Expend","money":5,"channel":"微信","time":$now}"""
        val raw = """{"title":"微信支付","text":"已支付¥5.00","t":1}"""
        assertEquals(200, analyze("com.tencent.mm", raw).code)
        assertEquals(400, analyze("com.tencent.mm", raw).code)
    }

    @Test fun noRuleFallsBackToAiOnce() {
        ai.enqueue(MockResponse().setBody(
            """{"choices":[{"message":{"role":"assistant","content":"{\"type\":\"Expend\",\"money\":12.8,\"shopName\":\"便利店\",\"time\":\"\"}"}}]}"""
        ).setHeader("Content-Type", "application/json"))
        val r = analyze("com.unknown.app", """{"text":"消费12.80元","t":$now}""")
        assertEquals(1, ai.requestCount)
        assertNotNull(r)
    }

    @Test fun invalidTypeIsRejected() = runBlocking {
        val r = BillService(db, jsExecutor = js).analyze(AnalysisParams("a", "BAD", false, "x"), app)
        assertEquals(400, r.code)
    }
}
