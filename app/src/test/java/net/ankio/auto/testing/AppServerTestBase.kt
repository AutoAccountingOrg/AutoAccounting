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
        db = Room.inMemoryDatabaseBuilder(app, AppDatabase::class.java).allowMainThreadQueries().build()
        Db.useForTest(db)
        val port = ServerSocket(0).use { it.localPort }
        engine = embeddedServer(Netty, port = port, host = "127.0.0.1") { module(app) }.start(wait = false)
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
}
