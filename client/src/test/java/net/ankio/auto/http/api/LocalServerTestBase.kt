package net.ankio.auto.http.api

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.ktor.server.engine.ApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import net.ankio.auto.http.LocalNetwork
import org.ezbook.server.Server
import org.ezbook.server.db.AppDatabase
import org.ezbook.server.db.Db
import org.ezbook.server.server.module
import org.junit.After
import org.junit.Before
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.ServerSocket

/**
 * 客户端 API 集成测试基类：在随机端口启动真实的本地服务（路由 + 内存 Room），
 * 客户端 API 经 HTTP 调用，覆盖序列化、路径与参数拼接、错误处理。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
abstract class LocalServerTestBase {
    protected lateinit var app: Application
    protected lateinit var db: AppDatabase
    private lateinit var engine: ApplicationEngine
    private val defaultBase = LocalNetwork.baseUrl

    @Before fun startServer() {
        app = ApplicationProvider.getApplicationContext()
        Server.application = app
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        Db.useForTest(db)
        val port = ServerSocket(0).use { it.localPort }
        engine = embeddedServer(Netty, port = port, host = "127.0.0.1") { module(app) }.start(wait = false)
        LocalNetwork.baseUrl = "http://127.0.0.1:$port"
    }

    @After fun stopServer() {
        engine.stop(0, 500)
        LocalNetwork.baseUrl = defaultBase
        db.close()
    }
}
