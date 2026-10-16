package net.ankio.auto.testing

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import io.ktor.server.engine.ApplicationEngine
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import net.ankio.auto.App
import net.ankio.auto.http.LicenseNetwork
import net.ankio.auto.http.LocalNetwork
import net.ankio.auto.storage.CacheManager
import net.ankio.auto.utils.PrefManager
import okhttp3.mockwebserver.MockWebServer
import org.ezbook.server.Server
import org.ezbook.server.db.AppDatabase
import org.ezbook.server.db.Db
import org.ezbook.server.server.module
import kotlinx.coroutines.async
import org.junit.After
import org.junit.Before
import java.net.ServerSocket

/**
 * App 层集成测试基类：真实本地服务（路由 + 内存 Room）+ 授权服务桩（MockWebServer）。
 */
abstract class AppServerTestBase {
    protected val app: TestApp = ApplicationProvider.getApplicationContext()
    protected lateinit var db: AppDatabase
    protected val license = MockWebServer()
    private lateinit var engine: ApplicationEngine
    private val defaultLocal = LocalNetwork.baseUrl
    private val defaultLicense = LicenseNetwork.url

    @Before fun startServers() {
        PrefManager.useForTest(app.getSharedPreferences("it", Context.MODE_PRIVATE).also { it.edit().clear().commit() })
        CacheManager.clear()
        net.ankio.theme.ThemeSettings.init(app)
        Server.application = app
        net.ankio.auto.utils.SystemUtils.init(app)
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        Db.useForTest(db)
        // 随机端口在释放与绑定之间可能被占用，失败时换端口重试
        var port = 0
        engine = (1..5).firstNotNullOf {
            port = ServerSocket(0).use { s -> s.localPort }
            runCatching { embeddedServer(Netty, port = port, host = "127.0.0.1") { module(app) }.start(wait = false) }.getOrNull()
        }
        LocalNetwork.baseUrl = "http://127.0.0.1:$port"
        license.start()
        LicenseNetwork.url = license.url("/").toString().trimEnd('/')
        App.licenseNetwork = LicenseNetwork()
    }

    @After fun stopServers() {
        engine.stop(0, 500)
        license.shutdown()
        LocalNetwork.baseUrl = defaultLocal
        LicenseNetwork.url = defaultLicense
        db.close()
    }

    /** 在 IO 线程执行挂起逻辑，同时推进 Robolectric 主线程（被测代码会切到 Main），避免死锁 */
    protected fun <T> drive(block: suspend () -> T): T {
        @OptIn(kotlinx.coroutines.DelicateCoroutinesApi::class)
        val job = kotlinx.coroutines.GlobalScope.async(kotlinx.coroutines.Dispatchers.IO) { block() }
        val end = System.currentTimeMillis() + 60_000
        while (!job.isCompleted) {
            check(System.currentTimeMillis() < end) { "drive timed out" }
            org.robolectric.shadows.ShadowLooper.idleMainLooper(); Thread.sleep(10)
        }
        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        job.getCompletionExceptionOrNull()?.let { throw it }
        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        return job.getCompleted()
    }
}
