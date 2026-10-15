package net.ankio.auto.service

import android.content.Intent
import net.ankio.auto.BuildConfig
import net.ankio.auto.autoApp
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.service.api.ICoreService
import net.ankio.auto.storage.Logger
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.engine.JsNativeLoader
import org.ezbook.server.Server

class BackgroundHttpService : ICoreService() {


    private lateinit var httpService: Server

    override fun onCreate(coreService: CoreService) {
        super.onCreate(coreService)

        if (WorkMode.isOcrOrLSPatch()) {
            if (Server.isPortOccupied()) {
                Logger.d("Server port ${Server.PORT} already occupied, skip duplicate initialization")
                return
            }

            Logger.d("Starting local server in app process (OCR or LSPatch mode)")
            val apkPath = coreService.packageManager
                .getApplicationInfo(BuildConfig.APPLICATION_ID, 0)
                .sourceDir

            Server.packageName = BuildConfig.APPLICATION_ID
            Server.versionName = BuildConfig.VERSION_NAME
            Server.versionCode = BuildConfig.VERSION_CODE
            Server.debugPackage = BuildConfig.DEBUG

            /**
             * js引擎
             */
            JsNativeLoader.load(apkPath) { msg, tr -> if (tr == null) Logger.d(msg) else Logger.e(msg, tr) }
            /**
             * 启动自动记账服务
             */
            httpService = Server(autoApp)

            httpService.startServer()

            Logger.d("Server start success")

        } else {
            Logger.d("Skipped hook initialization for workMode=${PrefManager.workMode}")
        }
    }


    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int) {
        Logger.d("onStartCommand invoked - intent=$intent, flags=$flags, startId=$startId")
    }

    override fun onDestroy() {
        Logger.d("onDestroy invoked, cleaning up if necessary")
        if (::httpService.isInitialized) httpService.stopServer()
    }
}
