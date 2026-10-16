package net.ankio.auto.service

import android.app.Notification
import android.content.Context
import android.content.Intent
import android.os.Process
import android.provider.Telephony
import android.service.notification.StatusBarNotification
import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.http.LocalNetwork
import net.ankio.auto.testing.TestApp
import net.ankio.auto.utils.PrefManager
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper
import java.util.concurrent.TimeUnit

/** 通知/短信入口：白名单、关键字、黑名单、去重过滤后才发起识别请求，且参数正确 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class IntakePipelineTest {
    private val app: TestApp = ApplicationProvider.getApplicationContext()
    private val mock = MockWebServer()
    private val defaultBase = LocalNetwork.baseUrl
    private val seq = System.nanoTime()

    @Before fun setUp() {
        PrefManager.useForTest(app.getSharedPreferences("ip", Context.MODE_PRIVATE).also { it.edit().clear().commit() })
        PrefManager.appWhiteList = mutableListOf("com.tencent.mm")
        PrefManager.dataFilter = "支付\n收款"
        PrefManager.dataFilterBlacklist = "广告"
        repeat(40) { mock.enqueue(MockResponse().setBody("""{"code":200,"msg":"ok","data":null}""")) }
        mock.start()
        LocalNetwork.baseUrl = mock.url("/").toString().trimEnd('/')
    }

    @After fun tearDown() { LocalNetwork.baseUrl = defaultBase; mock.shutdown() }

    private fun next(): RecordedRequest? {
        val end = System.currentTimeMillis() + 3000
        while (System.currentTimeMillis() < end) {
            ShadowLooper.idleMainLooper()
            mock.takeRequest(20, TimeUnit.MILLISECONDS)?.takeIf { it.path!!.contains("js/analysis") }?.let { return it }
        }
        return null
    }

    @Suppress("DEPRECATION")
    private fun post(pkg: String, title: String, text: String, id: Int, `when`: Long) {
        val n = Notification.Builder(app, "c").setContentTitle(title).setContentText(text).setWhen(`when`).build()
        val sbn = StatusBarNotification(pkg, pkg, id, null, Process.myUid(), 0, 0, n, Process.myUserHandle(), `when`)
        NotificationService().onNotificationPosted(sbn)
    }

    @Test fun notificationFilteringAndDedup() {
        val t = 1_700_000_000_000L + seq % 1000
        post("com.tencent.mm", "微信支付", "支付成功 ¥31.00 #$seq", 1, t)
        val r = next()!!
        assertTrue(r.path, r.path!!.contains("type=NOTICE") && r.path!!.contains("app=com.tencent.mm"))
        val body = r.body.readUtf8()
        assertTrue(body, body.contains("微信支付") && body.contains("31.00"))

        post("com.tencent.mm", "微信支付", "支付成功 ¥31.00 #$seq", 1, t)   // 同一事件重投
        post("com.other.app", "微信支付", "支付成功 #$seq b", 2, t)         // 不在白名单
        post("com.tencent.mm", "群消息", "今天吃什么 #$seq", 3, t)           // 无关键字
        post("com.tencent.mm", "微信支付", "支付广告 #$seq", 4, t)           // 黑名单
        post("com.tencent.mm", "", "", 5, t)                                  // 空
        assertEquals("only the first event is analysed", null, next())

        post("com.tencent.mm", "微信支付", "支付成功 ¥31.00 #$seq", 1, t + 30_000) // 真实的第二笔
        assertTrue(next()!!.path!!.contains("type=NOTICE"))
    }

    @Test fun smsAppNotificationIsAnalysedAsSms() {
        PrefManager.appWhiteList = mutableListOf("com.android.mms")
        post("com.android.mms", "95588", "您尾号1234卡支付 ¥9.9 #$seq", 1, 1L)
        val r = next()!!
        assertTrue(r.path, r.path!!.contains("type=DATA") && r.path!!.contains("app=com.android.phone"))
    }

    /** 构造 UCS2 编码的 SMS-DELIVER PDU */
    private fun pdu(from: String, body: String): ByteArray {
        val digits = from.padEnd(from.length + from.length % 2, 'F')
        val addr = digits.chunked(2).joinToString("") { "${it[1]}${it[0]}" }
        val ud = body.toByteArray(Charsets.UTF_16BE)
        val hex = "00" + "04" + "%02X".format(from.length) + "81" + addr + "00" + "08" +
            "62109121000000" + "%02X".format(ud.size) + ud.joinToString("") { "%02X".format(it) }
        return hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    private fun sms(body: String) = Intent(Telephony.Sms.Intents.SMS_RECEIVED_ACTION).apply {
        putExtra("pdus", arrayOf<Any>(pdu("95588", body)))
        putExtra("format", "3gpp")
    }

    @Test fun smsReceiverFiltersSpoofingDupesAndKeywords() {
        val body = "工商银行 您尾号1234卡支付 9.90元 #$seq"
        SmsReceiver().onReceive(app, Intent("fake.action").apply { putExtras(sms(body)) })
        assertEquals("spoofed action ignored", null, next())

        SmsReceiver().onReceive(app, sms(body))
        val r = next()!!
        assertTrue(r.path!!.contains("type=DATA"))
        val json = r.body.readUtf8()
        assertTrue(json, json.contains("95588") && json.contains("尾号1234"))

        SmsReceiver().onReceive(app, sms(body))               // 重复投递
        SmsReceiver().onReceive(app, sms("验证码 123456 #$seq")) // 无关键字
        assertEquals(null, next())
    }
}
