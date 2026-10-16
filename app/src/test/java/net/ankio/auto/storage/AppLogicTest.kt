package net.ankio.auto.storage

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import net.ankio.auto.storage.backup.WebDAVManager
import net.ankio.auto.testing.TestApp
import net.ankio.auto.utils.BillTool
import net.ankio.auto.utils.PrefManager
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.Collections

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class AppLogicTest {
    private val app: TestApp = ApplicationProvider.getApplicationContext()

    @Before fun prefs() {
        val p = app.getSharedPreferences("t", Context.MODE_PRIVATE)
        p.edit().clear().commit()
        PrefManager.useForTest(p)
        CacheManager.clear()
    }

    @After fun reset() = PrefManager.useForTest(null)

    @Test fun cacheStringsBytesExpiryAndCleanup() {
        CacheManager.putString("k", "值", 60_000)
        assertEquals("值", CacheManager.getString("k"))
        CacheManager.putBytes("b", byteArrayOf(1, 2, 3), 60_000)
        assertArrayEquals(byteArrayOf(1, 2, 3), CacheManager.getBytes("b"))
        CacheManager.putStringForever("f", "永久")
        CacheManager.putString("old", "x", 1)
        Thread.sleep(10)
        assertNull("过期后读不到", CacheManager.getString("old"))
        CacheManager.putString("old2", "x", 1)
        Thread.sleep(10)
        assertTrue(CacheManager.cleanup() >= 1)
        assertEquals("永久", CacheManager.getString("f"))
        assertTrue(CacheManager.remove("k"))
        assertNull(CacheManager.getString("k"))
        CacheManager.clear()
        assertNull(CacheManager.getString("f"))
    }

    @Test fun billToolTypeMappingConversionAndSyncPreparation() {
        assertEquals(BillType.Expend, BillTool.getType(BillType.ExpendLending))
        assertEquals(BillType.Income, BillTool.getType(BillType.IncomeRefund))
        assertEquals(BillType.Transfer, BillTool.getType(BillType.Transfer))
        assertEquals("餐饮 - 午餐", BillTool.getCateName("餐饮", "午餐"))
        assertEquals("餐饮", BillTool.getCateName("餐饮"))
        // 多币种关闭时无换算提示
        PrefManager.featureMultiCurrency = false
        assertNull(BillTool.getConversionText(BillInfoModel(money = 10.0)))
        PrefManager.featureFee = false
        PrefManager.featureAssetManage = false
        val prepared = BillTool.prepareBillForSync(BillInfoModel(type = BillType.Transfer, fee = 2.0, accountNameFrom = "A", accountNameTo = "B"))
        assertEquals(BillType.Expend, prepared.type)
        assertEquals(0.0, prepared.fee, 0.0)
        assertEquals("", prepared.accountNameFrom)
        BillTool.getStyle(BillType.Income)
    }

    @Test fun webdavUploadCleanupLatestAndDownload() = runBlocking<Unit> {
        val files = Collections.synchronizedSet(sortedSetOf("2026-10-01.pk", "2026-10-02.pk", "2026-10-03.pk", "note.txt"))
        val methods = Collections.synchronizedList(mutableListOf<String>())
        val server = MockWebServer()
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest): MockResponse {
                val name = request.requestUrl!!.pathSegments.last()
                methods += "${request.method} $name ${request.getHeader("Authorization")?.take(5)}"
                return when (request.method) {
                    "MKCOL" -> MockResponse().setResponseCode(405)
                    "PUT" -> { files += name; MockResponse().setResponseCode(201) }
                    "DELETE" -> { files -= name; MockResponse().setResponseCode(204) }
                    "GET" -> MockResponse().setBody("content-of-$name")
                    "PROPFIND" -> MockResponse().setResponseCode(207).setBody(
                        """<ns0:multistatus xmlns:ns0="DAV:"><ns0:response><ns0:href>/dav/AutoAccounting/</ns0:href></ns0:response>""" +
                            files.joinToString("") { "<ns0:response><ns0:href>/dav/AutoAccounting/$it</ns0:href></ns0:response>" } +
                            "</ns0:multistatus>"
                    )
                    else -> MockResponse().setResponseCode(400)
                }
            }
        }
        server.start()
        try {
            PrefManager.webdavUrl = server.url("/dav/").toString()
            PrefManager.webdavUser = "u"
            PrefManager.webdavPassword = "p"
            PrefManager.backupKeepCount = 2
            val dav = WebDAVManager()
            val local = File(app.cacheDir, "b.pk").apply { writeText("data") }
            assertTrue(dav.upload(local, "2026-10-04.pk").isSuccess)
            // 只保留最新 2 个 .pk，其他类型文件不动
            assertEquals(sortedSetOf("2026-10-03.pk", "2026-10-04.pk", "note.txt"), files.toSortedSet())
            assertTrue(methods.all { it.endsWith("Basic") })
            assertEquals("2026-10-04.pk", dav.listLatest().getOrThrow())
            val out = File(app.cacheDir, "dl.pk")
            assertTrue(dav.download("2026-10-04.pk", out).isSuccess)
            assertEquals("content-of-2026-10-04.pk", out.readText())
        } finally {
            server.shutdown()
        }
    }
}
