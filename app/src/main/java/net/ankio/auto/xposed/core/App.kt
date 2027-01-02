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
import android.content.Context
import com.hjq.toast.Toaster
import de.robv.android.xposed.IXposedHookLoadPackage
import de.robv.android.xposed.IXposedHookZygoteInit
import de.robv.android.xposed.XposedBridge
import de.robv.android.xposed.callbacks.XC_LoadPackage
import net.ankio.auto.BuildConfig
import net.ankio.auto.xposed.XposedModule
import net.ankio.auto.xposed.core.api.HookerManifest
import net.ankio.auto.xposed.core.hook.Hooker
import net.ankio.auto.xposed.core.logger.XposedLogger
import net.ankio.auto.xposed.core.utils.AdaptationUtils
import net.ankio.auto.xposed.core.utils.AppRuntime
import net.ankio.auto.xposed.core.utils.CoroutineUtils
import net.ankio.auto.xposed.core.utils.DataUtils
import net.ankio.auto.xposed.core.utils.DataUtils.set
import net.ankio.auto.xposed.core.utils.MessageUtils
import net.ankio.auto.xposed.core.utils.NetSecurityUtils
import org.ezbook.server.constant.DefaultData
import org.ezbook.server.constant.Setting


class App : IXposedHookLoadPackage, IXposedHookZygoteInit {

    companion object {
        const val TAG = "HookerEnvironment"
    }

    /**
     * 在目标应用的 Application 就绪（onCreate 之后）时执行 callback，只执行一次。
     *
     * 系统进程（packageName == "android"）没有 Application，直接回调 null。
     *
     * 不要改成 Hook Instrumentation.callApplicationOnCreate：它只有一行，目标应用用自己的 Instrumentation
     * 子类调它时（如支付宝）会被 dex2oat 内联，Hook 永远不触发也不报错。attach 的调用者由框架反优化，不受影响。
     */
    private fun hookAppContext(
        manifest: HookerManifest,
        callback: (Application?) -> Unit
    ) {
        XposedLogger.d("start hook app context")
        if (manifest.packageName == "android") {
            callback(null)
            return
        }
        // 最先开始 attach 的是系统创建的 Application；带壳时它是壳，真正的 Application 由壳在途中自己创建
        var created: Any? = null
        Hooker.onceBefore(Application::class.java, "attach", Context::class.java) { param ->
            created = param.thisObject
            true
        }
        Hooker.onceAfter(Application::class.java, "attach", Context::class.java) { param ->
            if (param.thisObject !== created) return@onceAfter false
            // onCreate 可能声明在父类里
            Hooker.onceAfter(param.thisObject.javaClass.getMethod("onCreate").declaringClass, "onCreate") {
                if (it.thisObject !== created) return@onceAfter false
                // 系统在调它的 onCreate 之前登记 Application，壳最晚在里面换成真正的那个，所以要等它执行完再取
                val application = (created as Application).baseContext.applicationContext as Application
                XposedLogger.d("Hook Application success: ${manifest.packageName} -> ${application.javaClass.name}")
                callback(application)
                true
            }
            true
        }
    }

    /**
     * 查找目标应用的Hook清单
     */
    private fun findTargetApp(pkg: String?, processName: String?): HookerManifest? {
        if (pkg == null) return null
        XposedModule.get().forEach {
            val process = it.processName.ifEmpty { it.packageName }
            if (it.packageName == pkg) {
                if (processName == null || process == processName) return it
                else {
                    XposedLogger.d("Process name mismatch: expected ${process}, got ${processName}")
                }
            }
        }
        return null
    }

    /**
     * 加载包时的回调
     */
    override fun handleLoadPackage(lpparam: XC_LoadPackage.LoadPackageParam) {
        val targetApp = findTargetApp(lpparam.packageName, lpparam.processName) ?: return

        XposedLogger.app = lpparam.packageName
        // 如果无法通过api获取当前是否为调试模式应该默认会退到调试模式，因为此时的API服务尚未启动或者被其他应用阻止
        // 会退到调试模式有利于用户通过xposed日志反馈问题

        XposedLogger.extendLoggerPrinter = {
            XposedBridge.log(it)
        }

        AppRuntime.classLoader = lpparam.classLoader

        hookAppContext(targetApp) { application ->
            val classLoader = application?.classLoader ?: lpparam.classLoader
            AppRuntime.init(application, classLoader, targetApp)
            XposedLogger.i("Init hook: ${AppRuntime.name}, version: ${BuildConfig.VERSION_NAME}, app path: ${AppRuntime.application?.applicationInfo?.sourceDir}")
            // 设置允许明文
            NetSecurityUtils.allowCleartextTraffic()
            // 初始化Toast
            application?.let { Toaster.init(it) }
            //
            if (!AdaptationUtils.autoAdaption(targetApp)) {
                XposedLogger.w("Auto adaptation failed, ${AppRuntime.manifest.appName} will not be hooked")
                return@hookAppContext
            }

            startHooker(targetApp)
        }
    }


    /**
     * 初始化 Hook 清单与子 Hooker。
     *
     * 使用 [Throwable] 捕获失败：`findMethodExact` 等对宿主 ABI 不匹配时会抛出 [NoSuchMethodError]（属 [Error]），
     * 仅捕获 [Exception] 无法拦截，会导致 LSPosed 打印未处理异常。
     */
    private fun startHooker(manifest: HookerManifest) {


        // 启动Hook
        try {
            manifest.hookLoadPackage()
        } catch (e: Throwable) {
            XposedLogger.e(e)
        }

        manifest.partHookers.forEach { hooker ->
            val hookerName = hooker.javaClass.simpleName
            XposedLogger.d("Init part hooker: $hookerName")

            try {
                hooker.hook()
                XposedLogger.d("Part hooker init success: $hookerName")
            } catch (e: Throwable) {
                XposedLogger.d("Part hooker error: ${e.message}")
                XposedLogger.e(e)
                set("adaptation_version", "0")
            }
        }

        XposedLogger.d("Hook init success, ${AppRuntime.manifest.appName}")

        // 成功通知
        if (!manifest.systemApp &&
            manifest.packageName != BuildConfig.APPLICATION_ID
        ) {
            CoroutineUtils.withMain {
                if (DataUtils.configBoolean(Setting.LOAD_SUCCESS, DefaultData.LOAD_SUCCESS)) {
                    MessageUtils.toast("自动记账加载成功")
                }
            }
        }
    }


    override fun initZygote(startupParam: IXposedHookZygoteInit.StartupParam?) {
        AppRuntime.modulePath = startupParam?.modulePath ?: ""
    }


}