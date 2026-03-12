/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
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

package net.ankio.auto.ui.screen.intro.sync

import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.http.api.BookNameAPI
import net.ankio.auto.utils.PrefManager

/** 同步状态 */
enum class SyncState { NOT_SYNCED, SYNCED }

/** 同步资产页 ViewModel */
class SyncViewModel : ViewModel() {

    /** 当前记账应用是否支持资产同步 */
    val syncSupported: Boolean = AppAdapterManager.adapter().supportSyncAssets()

    /** 当前记账应用名称（不支持同步时用于提示） */
    val appName: String = AppAdapterManager.adapter().name

    /** 当前工作模式字符串资源 ID（不支持同步时用于提示） */
    val workModeResId: Int = when (PrefManager.workMode) {
        WorkMode.Xposed -> R.string.xposed_mode_title
        WorkMode.LSPatch -> R.string.lspatch_mode_title
        WorkMode.Ocr -> R.string.ocr_mode_title
    }

    /** 同步状态：未同步 / 已同步 */
    val syncState = mutableStateOf(SyncState.NOT_SYNCED)

    private var pollJob: Job? = null

    /** 开始轮询同步状态（支持同步时调用），超时后自动停止 */
    fun startPolling() {
        if (!syncSupported) return
        pollJob?.cancel()
        pollJob = viewModelScope.launch {
            val startTime = System.currentTimeMillis()
            while (isActive) {
                if (System.currentTimeMillis() - startTime > POLL_TIMEOUT_MS) break
                val synced = BookNameAPI.list().isNotEmpty()
                syncState.value = if (synced) SyncState.SYNCED else SyncState.NOT_SYNCED
                if (synced) break
                delay(POLL_INTERVAL)
            }
        }
    }

    /** 停止轮询 */
    fun stopPolling() {
        pollJob?.cancel()
        pollJob = null
    }

    /** 触发同步（调用 adapter.syncAssets） */
    fun triggerSync() {
        if (!syncSupported) return
        AppAdapterManager.adapter().syncAssets()
    }

    override fun onCleared() {
        super.onCleared()
        stopPolling()
    }

    companion object {
        private const val POLL_INTERVAL = 1_000L

        /** 轮询超时（毫秒），超时后停止轮询 */
        private const val POLL_TIMEOUT_MS = 60_000L
    }
}
