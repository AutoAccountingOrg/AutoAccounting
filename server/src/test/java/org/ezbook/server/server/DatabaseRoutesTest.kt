package org.ezbook.server.server

import android.app.Application
import android.database.sqlite.SQLiteDatabase
import androidx.test.core.app.ApplicationProvider
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.server.testing.handleRequest
import io.ktor.server.testing.setBody
import io.ktor.server.testing.withTestApplication
import kotlinx.coroutines.runBlocking
import org.ezbook.server.Server
import org.ezbook.server.db.Db
import org.ezbook.server.db.model.LogModel
import org.ezbook.server.db.model.SettingModel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

/** /db 路由：使用真实文件库（Db.init），验证导出（去日志）、导入替换、清空与错误分支 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DatabaseRoutesTest {
    private lateinit var app: Application

    @Before fun init() {
        app = ApplicationProvider.getApplicationContext()
        Server.application = app
        Db.init(app)
    }

    @After fun close() { runCatching { Db.get().close() } }

    private fun put(key: String, v: String) = runBlocking { Db.get().settingDao().set(key, v) }
    private fun value(key: String) = runBlocking { Db.get().settingDao().query(key)?.value }

    @Test fun exportImportClearRoundTrip() {
        put("k", "exported")
        runBlocking { Db.get().logDao().insert(LogModel(message = "noise")) }
        withTestApplication({ module(app) }) {
            val bytes = handleRequest(HttpMethod.Get, "/db/export").response.byteContent!!
            val exported = File(app.cacheDir, "exp.db").apply { writeBytes(bytes) }
            SQLiteDatabase.openDatabase(exported.path, null, SQLiteDatabase.OPEN_READONLY).use { x ->
                x.rawQuery("SELECT value FROM SettingModel WHERE `key`='k'", null).use { c -> c.moveToFirst(); assertEquals("exported", c.getString(0)) }
                x.rawQuery("SELECT count(*) FROM LogModel", null).use { c -> c.moveToFirst(); assertEquals("export strips logs", 0, c.getInt(0)) }
            }

            put("k", "changed")
            val imp = handleRequest(HttpMethod.Put, "/db/import") {
                addHeader(HttpHeaders.ContentType, "application/octet-stream")
                setBody(bytes)
            }.response.content!!
            assertTrue(imp, imp.contains("\"code\":200"))
            assertEquals("import replaces db", "exported", value("k"))

            val empty = handleRequest(HttpMethod.Post, "/db/import") {
                addHeader(HttpHeaders.ContentType, "application/octet-stream")
                addHeader(HttpHeaders.ContentLength, "0")
            }.response.content!!
            assertTrue(empty, empty.contains("\"code\":500"))
            val multipart = handleRequest(HttpMethod.Post, "/db/import") {
                addHeader(HttpHeaders.ContentType, "multipart/form-data; boundary=x")
                setBody("--x--")
            }.response.content!!
            assertTrue(multipart, multipart.contains("Multipart"))
            assertEquals("failed imports leave db intact", "exported", value("k"))

            val clr = handleRequest(HttpMethod.Post, "/db/clear").response.content!!
            assertTrue(clr, clr.contains("\"code\":200"))
            assertNull("clear wipes data", value("k"))
        }
    }

    @Test fun cleanupRemovesResidualFiles() = runBlocking {
        val stale = File(app.filesDir, "autoAccount_backup_1.db").apply { writeText("x") }
        val staging = app.getDatabasePath("db_backup.db").apply { parentFile!!.mkdirs(); writeText("x") }
        Db.cleanupResidualBackups(app)
        assertTrue(!stale.exists() && !staging.exists())
    }
}
