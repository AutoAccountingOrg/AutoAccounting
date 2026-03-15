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

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Sms
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.accessibility.selecttospeak.SelectToSpeakService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.ankio.auto.R
import net.ankio.auto.autoApp
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.http.LocalNetwork
import net.ankio.auto.service.CoreService
import net.ankio.auto.service.NotificationService
import net.ankio.auto.service.OverlayService
import net.ankio.auto.service.SmsReceiver
import net.ankio.auto.service.ocr.OcrTools
import net.ankio.auto.utils.SystemUtils
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.xposed.XposedModule

/** 权限卡片三种状态 */
enum class PermState { GRANTED, MISSING_REQUIRED, MISSING_OPTIONAL }

/** 权限项数据：持有 VM 的 state，VM 负责构建 */
data class PermItem(
    val state: MutableState<Boolean>,
    val iconVector: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val isRequired: Boolean = true
)

/** 权限申请页 ViewModel：权限列表、刷新、点击、下一步逻辑均由 VM 处理 */
class PermissionViewModel : ViewModel() {

    val overlayState = mutableStateOf(false)
    val ocrAccessibilityState = mutableStateOf(false)
    val smsState = mutableStateOf(false)
    val notificationState = mutableStateOf(false)
    val xposedState = mutableStateOf(false)
    val xposedRebootState = mutableStateOf(false)
    val networkState = mutableStateOf(false)

    val expandedIndexState = mutableIntStateOf(-1)

    /** 根据 WorkMode 构建权限列表，Screen 仅负责展示 */
    fun buildPerms(context: Context): List<PermItem> = buildList {
        add(
            PermItem(
                overlayState,
                Icons.Filled.Layers,
                R.string.perm_overlay_title,
                R.string.perm_overlay_desc,
                true
            )
        )
        if (WorkMode.isOcr()) {
            add(
                PermItem(
                    ocrAccessibilityState,
                    Icons.Filled.Accessibility,
                    R.string.perm_ocr_perm_accessibility,
                    R.string.ocr_auth_accessibility_description,
                    false
                )
            )
        }
        if (!WorkMode.isXposed()) {
            add(
                PermItem(
                    smsState,
                    Icons.Filled.Sms,
                    R.string.perm_sms_title,
                    R.string.perm_sms_desc_optional,
                    false
                )
            )
            add(
                PermItem(
                    notificationState,
                    Icons.Filled.Notifications,
                    R.string.perm_notification_title,
                    R.string.perm_notification_desc_optional,
                    false
                )
            )
        } else {
            add(
                PermItem(
                    xposedState,
                    Icons.Filled.Extension,
                    R.string.perm_xposed_title,
                    R.string.perm_xposed_desc,
                    true
                )
            )
            add(
                PermItem(
                    xposedRebootState,
                    Icons.Filled.Refresh,
                    R.string.perm_xposed_reboot_title,
                    R.string.perm_xposed_reboot_desc,
                    true
                )
            )
        }
        add(
            PermItem(
                networkState,
                Icons.Filled.NetworkCheck,
                R.string.perm_network_title,
                R.string.perm_network_desc,
                true
            )
        )
    }

    /** 刷新所有权限状态 */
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
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
        }
    }

    /** 点击权限卡片：执行对应跳转逻辑 */
    fun onPermAction(context: Context, perm: PermItem) {
        when (perm.state) {
            overlayState -> OverlayService.startPermissionActivity(context)
            ocrAccessibilityState -> viewModelScope.launch { OcrTools.requestPermission() }
            smsState -> (context as? Activity)?.let { SmsReceiver.startPermissionActivity(it) }
            notificationState -> NotificationService.startPermissionActivity(context)
            xposedState -> ToastUtils.info(R.string.perm_xposed_tip)
            xposedRebootState -> ToastUtils.info(R.string.perm_xposed_reboot_tip)
            networkState ->
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )

            else -> {}
        }
        refreshAll(context)
    }

    /** 下一步：校验必需权限、可选提示、启动 CoreService、回调 onNext */
    fun handleNext(context: Context, perms: List<PermItem>, onNext: () -> Unit) {
        val requiredAllGranted = perms.all { !it.isRequired || it.state.value }
        if (!requiredAllGranted) {
            ToastUtils.error(R.string.perm_required_not_complete)
            return
        }
        val missingOptional = perms.count { !it.isRequired && !it.state.value }
        if (missingOptional > 0) {
            ToastUtils.info(autoApp.getString(R.string.perm_optional_missing_hint, missingOptional))
        }
        if (WorkMode.isOcrOrLSPatch() && context is Activity) {
            CoreService.start(context, null)
        }
        onNext()
    }

    fun setExpandedIndex(index: Int) {
        expandedIndexState.intValue = index
    }
}
