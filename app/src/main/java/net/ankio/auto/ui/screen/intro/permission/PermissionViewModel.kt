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

package net.ankio.auto.ui.screen.intro.permission

import android.content.Context
import android.content.pm.PackageManager
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.accessibility.selecttospeak.SelectToSpeakService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.http.LocalNetwork
import net.ankio.auto.service.NotificationService
import net.ankio.auto.service.OverlayService
import net.ankio.auto.service.SmsReceiver
import net.ankio.auto.utils.SystemUtils
import net.ankio.auto.xposed.XposedModule

/** 权限卡片三种状态，ordinal 对应 IntState 的值 */
enum class PermState { GRANTED, MISSING_REQUIRED, MISSING_OPTIONAL }

/** 权限申请页 ViewModel，每个权限一个可观察的 IntState，Screen 直接观察 */
class PermissionViewModel : ViewModel() {

    val overlayState = mutableStateOf(false)
    val ocrAccessibilityState = mutableStateOf(false)
    val smsState = mutableStateOf(false)
    val notificationState = mutableStateOf(false)
    val xposedState = mutableStateOf(false)
    val xposedRebootState = mutableStateOf(false)
    val networkState = mutableStateOf(false)

    val expandedIndexState = mutableIntStateOf(-1)

    /** 根据 WorkMode 刷新所有相关权限状态 */
    fun refreshAll(context: Context) {
        viewModelScope.launch {
            overlayState.value = OverlayService.hasPermission()
            if (WorkMode.isOcr()) {
                ocrAccessibilityState.value =
                    SystemUtils.isAccessibilityServiceEnabled(SelectToSpeakService::class.java)
            }
            if (!WorkMode.isXposed()) {
                smsState.value = SmsReceiver.hasPermission()
                notificationState.value = NotificationService.hasPermission()
            } else {
                xposedState.value = XposedModule.active()
                xposedRebootState.value = withContext(Dispatchers.IO) { LocalNetwork.isReachable() }
            }
            networkState.value = ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.ACCESS_NETWORK_STATE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }


    fun setExpandedIndex(index: Int) {
        expandedIndexState.intValue = index
    }
}
