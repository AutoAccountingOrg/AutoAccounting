/*
 * Copyright (C) 2024 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-3.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *   limitations under the License.
 */

package net.ankio.auto.xposed.core

import android.app.Application
import android.widget.Toast
import net.ankio.xposed.lib.bridge.XposedBridge
import kotlinx.coroutines.runBlocking
import net.ankio.auto.hook.BuildConfig
import net.ankio.auto.http.ClientConfig
import net.ankio.auto.http.ClientLogger
import net.ankio.auto.xposed.XposedModule
import net.ankio.auto.xposed.core.logger.XposedLogger
import net.ankio.auto.xposed.core.utils.remoteSetting
import net.ankio.theme.toast.ThemeToast
import net.ankio.xposed.lib.hook.utils.AppRuntime
import net.ankio.xposed.lib.hook.utils.MessageUtils
import net.ankio.xposed.lib.hook.utils.NetSecurityUtils
import net.ankio.xposed.lib.log.Logger
import org.ezbook.server.constant.DefaultData
import org.ezbook.server.constant.Setting

/**
 * Xposed 入口，类名写在 `assets/xposed_init`（legacy）和 `META-INF/xposed/java_init.list`（modern），不可改名。
 *
 * 加载、适配、启动 Hook 的流程都在 `:xposed` 的基类里，这里只提供自动记账的配置。
 */
class App : net.ankio.xposed.lib.hook.App() {

    override val hookers = XposedModule.get()

    override val debug = BuildConfig.DEBUG

    override val hostApplicationId = BuildConfig.APPLICATION_ID

    override val loadSuccessMessage = "自动记账加载成功"

    /** 要请求记账服务，基类保证在后台线程读取 */
    override val showLoadSuccessToast: Boolean
        get() = runBlocking {
            remoteSetting(Setting.LOAD_SUCCESS, DefaultData.LOAD_SUCCESS.toString()).toBoolean()
        }

    override fun setUpLogger() {
        ClientLogger.delegate = XposedLogger
        ClientConfig.versionCode = BuildConfig.VERSION_CODE
        XposedLogger.app = AppRuntime.manifest.packageName
        XposedLogger.extendLoggerPrinter = { XposedBridge.log(it) }
        Logger.install(XposedLogger.libLogger)
    }

    override fun onApplicationReady(application: Application?) {
        XposedLogger.i("Module version: ${BuildConfig.VERSION_NAME}")
        // 记账服务是本机明文 HTTP，读设置、上报数据和日志都依赖它
        NetSecurityUtils.allowCleartextTraffic()
        application?.let { ThemeToast.init(it) }
        MessageUtils.show = { app, msg ->
            try {
                ThemeToast.show(msg, ThemeToast.Style.Info)
            } catch (e: Throwable) {
                // 目标应用自带的 Compose 等依赖可能与模块冲突，退回系统 Toast
                Toast.makeText(app, msg, Toast.LENGTH_LONG).show()
            }
        }
    }
}
