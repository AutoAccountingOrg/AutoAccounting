package org.ezbook.server.server

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.ktor.http.HttpMethod
import io.ktor.server.testing.TestApplicationEngine
import io.ktor.server.testing.handleRequest
import io.ktor.server.testing.setBody
import io.ktor.server.testing.withTestApplication
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import org.ezbook.server.Server
import org.ezbook.server.db.AppDatabase
import org.ezbook.server.db.Db
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 路由测试基类：内存 Room + Ktor 测试引擎，走真实的路由/DAO/服务代码 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
abstract class RouteTestBase {
    protected lateinit var app: Application
    protected lateinit var db: AppDatabase

    @Before fun setUpDb() {
        app = ApplicationProvider.getApplicationContext()
        Server.application = app
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        Db.useForTest(db)
    }

    @After fun tearDownDb() = db.close()

    /** 在测试引擎中执行请求，返回解析后的 JSON 响应 */
    protected fun call(method: HttpMethod, uri: String, body: String? = null): JsonObject {
        var out = ""
        withTestApplication({ module(app) }) {
            out = req(method, uri, body)
        }
        return JsonParser.parseString(out).asJsonObject
    }

    protected fun get(uri: String) = call(HttpMethod.Get, uri)

    /** 查询参数编码（中文等） */
    protected fun enc(v: String): String = java.net.URLEncoder.encode(v, "UTF-8")
    protected fun post(uri: String, body: String = "{}") = call(HttpMethod.Post, uri, body)

    private fun TestApplicationEngine.req(method: HttpMethod, uri: String, body: String?): String =
        handleRequest(method, uri) {
            addHeader(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            if (body != null) setBody(body)
        }.response.content.orEmpty()

    protected fun JsonObject.ok(): JsonObject = also {
        check(get("code").asInt == 200) { "Expected code 200 but was $this" }
    }
}
