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

package net.ankio.auto.ui.screen.setting

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.http.license.ActivateAPI
import net.ankio.auto.storage.Logger
import net.ankio.auto.utils.PrefManager

interface ActivationRepository {
    val hasToken: Boolean
    /** 返回 null 成功，否则为失败原因 */
    suspend fun activate(code: String): String?
    suspend fun info(): Map<String, String>
    fun clearCache()

    object Default : ActivationRepository {
        override val hasToken get() = PrefManager.token.isNotEmpty()
        override suspend fun activate(code: String) = ActivateAPI.active(code)
        override suspend fun info() = ActivateAPI.info()
        override fun clearCache() = ActivateAPI.clearInfoCache()
    }
}

/** 激活卡片显示：文案资源 + 参数；activated 控制强调色 */
data class ActivationState(val activated: Boolean, val text: Int, val args: List<String> = emptyList())

sealed interface SettingMessage {
    data class Info(val res: Int) : SettingMessage
    data class Error(val res: Int, val args: List<String> = emptyList()) : SettingMessage
}

class SettingViewModel(
    private val repo: ActivationRepository = ActivationRepository.Default,
    private val notify: (SettingMessage) -> Unit = {},
) : ViewModel() {

    var activation by mutableStateOf(ActivationState(false, R.string.loading)); private set
    var showActivate by mutableStateOf(false); private set
    var activating by mutableStateOf(false); private set

    fun loadInfo() {
        if (!repo.hasToken) { activation = ActivationState(false, R.string.pro_activate_click_to_enter); return }
        activation = ActivationState(false, R.string.loading)
        viewModelScope.launch {
            val info = runCatching { repo.info() }.getOrDefault(emptyMap())
            activation = when {
                info.isEmpty() -> return@launch
                info.containsKey("error") -> {
                    Logger.e("Activation info API returned error: ${info["error"]}")
                    ActivationState(false, R.string.pro_activate_info_failed, listOf(info["error"] ?: ""))
                }
                else -> ActivationState(true, R.string.pro_activate_info_format,
                    listOf(info["count"] ?: "0", info["time"] ?: "?"))
            }
        }
    }

    fun openActivate() { showActivate = true }
    fun closeActivate() { if (!activating) showActivate = false }

    fun activate(code: String) {
        val c = code.trim()
        if (c.isEmpty()) { notify(SettingMessage.Error(R.string.pro_activate_code_format_error)); return }
        activating = true
        viewModelScope.launch {
            val result = try { repo.activate(c) } catch (e: Exception) {
                Logger.e("Activation code verification error: ${e.message}", e)
                e.message ?: "unknown"
            }
            activating = false
            if (result == null) {
                showActivate = false
                notify(SettingMessage.Info(R.string.pro_activate_success))
                repo.clearCache()
                loadInfo()
            } else notify(SettingMessage.Error(R.string.pro_activate_failed, listOf(result)))
        }
    }
}
