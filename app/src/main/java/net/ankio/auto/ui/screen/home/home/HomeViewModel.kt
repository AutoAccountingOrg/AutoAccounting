/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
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

package net.ankio.auto.ui.screen.home.home

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** 首页启动时可能弹出的提示（按优先级排队，一次只显示一个） */
sealed interface HomeNotice {
    data object Canary : HomeNotice
    data object HelpDoc : HomeNotice
    data class ServerMismatch(val serverVersion: String, val appVersion: String) : HomeNotice
    data object ServerUnreachable : HomeNotice
}

/** 首页依赖的偏好与环境，便于测试替换 */
interface HomeEnv {
    val appVersion: String
    var lastCanaryWarningVersion: String
    var helpDocumentationOpened: Boolean
    var debugMode: Boolean
    /** OCR / LSPatch 模式不检查本地服务 */
    val skipServerCheck: Boolean
    /** 本地服务版本，失败返回 failure */
    suspend fun serverVersion(): Result<String?>
}

fun shouldWarnCanary(appVersion: String, lastWarned: String) =
    appVersion.contains("Canary") && lastWarned != appVersion

class HomeViewModel(
    private val env: HomeEnv,
    private val retryDelays: List<Long> = listOf(3000L, 10000L, 30000L),
) : ViewModel() {
    private val queue = ArrayDeque<HomeNotice>()
    var notice by mutableStateOf<HomeNotice?>(null); private set

    init {
        if (shouldWarnCanary(env.appVersion, env.lastCanaryWarningVersion)) {
            env.lastCanaryWarningVersion = env.appVersion
            enqueue(HomeNotice.Canary)
        }
        if (!env.skipServerCheck) viewModelScope.launch { checkServer() }
    }

    private suspend fun checkServer() {
        for (attempt in 0..retryDelays.size) {
            val r = env.serverVersion()
            if (r.isSuccess) {
                val v = r.getOrNull().orEmpty()
                if (v != env.appVersion) enqueue(HomeNotice.ServerMismatch(v, env.appVersion))
                return
            }
            if (attempt < retryDelays.size) delay(retryDelays[attempt])
        }
        enqueue(HomeNotice.ServerUnreachable)
    }

    /** 每次回到首页：未读过帮助文档则提醒 */
    fun onResume() {
        if (!env.helpDocumentationOpened && notice != HomeNotice.HelpDoc && HomeNotice.HelpDoc !in queue) enqueue(HomeNotice.HelpDoc)
    }

    private fun enqueue(n: HomeNotice) {
        if (notice == null) notice = n else queue.addLast(n)
    }

    private fun next() { notice = queue.removeFirstOrNull() }

    /** 主按钮；返回 true 表示需要打开帮助文档 */
    fun confirm(): Boolean {
        val n = notice
        next()
        if (n == HomeNotice.HelpDoc) { env.helpDocumentationOpened = true; return true }
        return false
    }

    /** 次按钮 / 关闭 */
    fun dismiss() {
        if (notice == HomeNotice.Canary) env.debugMode = true
        next()
    }
}
