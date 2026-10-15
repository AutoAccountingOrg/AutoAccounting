package net.ankio.auto.xposed.hooks.qianji.tools

import android.app.Application
import android.net.Uri
import org.ezbook.server.constant.BillType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.SimpleDateFormat
import java.util.Locale

/** 钱迹回调 URI -> BillInfoModel 解析 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class QianJiUriTest {
    private fun ts(s: String) = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).parse(s)!!.time

    @Test fun parsesAllFields() {
        val uri = Uri.Builder().scheme("qianji").authority("publicapi").path("addbill")
            .appendQueryParameter("type", "3").appendQueryParameter("money", "12.5")
            .appendQueryParameter("time", "2026-10-15 13:50:00").appendQueryParameter("remark", "午餐")
            .appendQueryParameter("catename", "餐饮").appendQueryParameter("bookname", "家庭")
            .appendQueryParameter("accountname", "工商银行").appendQueryParameter("accountname2", "招商信用卡")
            .appendQueryParameter("fee", "0.3").appendQueryParameter("extendData", "x=1")
            .appendQueryParameter("id", "42").appendQueryParameter("currency", "USD").build()
        val b = QianJiUri.toAuto(uri)
        assertEquals(BillType.Transfer, b.type) // 3=信用卡还款 -> 转账
        assertEquals(12.5, b.money, 0.0)
        assertEquals(ts("2026-10-15 13:50:00"), b.time)
        assertEquals("午餐", b.remark); assertEquals("餐饮", b.cateName); assertEquals("家庭", b.bookName)
        assertEquals("工商银行", b.accountNameFrom); assertEquals("招商信用卡", b.accountNameTo)
        assertEquals(0.3, b.fee, 0.0); assertEquals("x=1", b.extendData); assertEquals(42L, b.id)
        assertTrue(b.currency, b.currency.contains("USD"))
    }

    @Test fun appliesDefaultsAndToleratesBadTime() {
        val b = QianJiUri.toAuto(Uri.parse("qianji://publicapi/addbill?time=not-a-date"))
        assertEquals(BillType.Expend, b.type)
        assertEquals(0.0, b.money, 0.0)
        assertEquals(0L, b.time)
        assertEquals("日常生活", b.bookName)
        assertTrue(b.currency.contains("CNY"))
    }
}
