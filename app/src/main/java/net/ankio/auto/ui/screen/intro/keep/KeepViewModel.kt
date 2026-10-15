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

package net.ankio.auto.ui.screen.intro.keep

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import net.ankio.auto.R
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.ui.utils.ToastUtils

/** 保活项数据：图标、标题、描述、点击回调 */
data class KeepItem(
    val iconVector: ImageVector,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val onClick: () -> Unit
)

/** 保活页 ViewModel：保活项列表与跳转逻辑均由 VM 处理 */
class KeepViewModel : ViewModel() {

    val expandedIndexState = mutableIntStateOf(-1)

    /** 是否 Xposed 模式（决定显示哪些保活项） */
    val isXposed: Boolean get() = WorkMode.isXposed()

    /** 根据工作模式构建保活项列表，Screen 仅负责展示 */
    fun buildItems(context: Context): List<KeepItem> = buildList {
        if (!isXposed) {
            add(
                KeepItem(
                    Icons.Filled.BatteryChargingFull,
                    R.string.keepalive_battery_title,
                    R.string.keepalive_battery_desc,
                    { openBatteryOptimization(context) }
                )
            )
        }
        add(
            KeepItem(
                Icons.Filled.RocketLaunch,
                R.string.keepalive_autostart_title,
                R.string.keepalive_autostart_desc,
                { openAutoStart(context) }
            )
        )
        if (!isXposed) {
            add(
                KeepItem(
                    Icons.Filled.Lock,
                    R.string.keepalive_tasklock_title,
                    R.string.keepalive_tasklock_desc,
                    { showTaskLockGuide() }
                )
            )
        }
        add(
            KeepItem(
                Icons.Filled.Notifications,
                R.string.keepalive_notification_title,
                R.string.keepalive_notification_desc,
                { openNotificationSettings(context) }
            )
        )
    }

    @SuppressLint("BatteryLife")
    private fun openBatteryOptimization(ctx: Context) {
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isIgnoringBatteryOptimizations(ctx.packageName)) {
            ToastUtils.info(R.string.keepalive_battery_already)
            return
        }
        val listIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (ctx.packageManager.resolveActivity(listIntent, 0) != null) {
            ctx.startActivity(listIntent)
            ToastUtils.info(R.string.keepalive_battery_tip_list)
            return
        }
        openAppDetailsFallback(ctx)
    }

    private fun openAppDetailsFallback(ctx: Context) {
        runCatching {
            ctx.startActivity(
                Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    "package:${ctx.packageName}".toUri()
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            ToastUtils.info(R.string.keepalive_battery_tip_details)
        }.onFailure { ToastUtils.error(R.string.keepalive_battery_fail) }
    }

    private fun openAutoStart(ctx: Context) {
        val candidates = listOf(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            ),
            ComponentName(
                "com.huawei.systemmanager",
                "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity"
            ),
            ComponentName(
                "com.coloros.safecenter",
                "com.coloros.safecenter.permission.startup.StartupAppListActivity"
            ),
            ComponentName(
                "com.coloros.oppoguardelf",
                "com.coloros.powermanager.fuelgaugebattery.ui.PowerSaveSmart"
            ),
            ComponentName(
                "com.vivo.permissionmanager",
                "com.vivo.permissionmanager.activity.BgStartUpManagerActivity"
            )
        )
        var launched = false
        for (comp in candidates) {
            val intent = Intent().apply {
                component = comp
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (ctx.packageManager.resolveActivity(intent, 0) != null) {
                runCatching { ctx.startActivity(intent) }.onSuccess { launched = true }
                if (launched) break
            }
        }
        if (!launched) {
            runCatching {
                ctx.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        "package:${ctx.packageName}".toUri()
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                ToastUtils.info(R.string.keepalive_autostart_tip)
            }.onFailure { ToastUtils.error(R.string.keepalive_autostart_fail) }
        }
    }

    private fun showTaskLockGuide() {
        ToastUtils.info(R.string.keepalive_tasklock_tip)
    }

    private fun openNotificationSettings(ctx: Context) {
        val intent = Intent().apply {
            action = Settings.ACTION_APP_NOTIFICATION_SETTINGS
            putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { ctx.startActivity(intent) }.onFailure { openAppDetailsFallback(ctx) }
    }

    fun setExpandedIndex(index: Int) {
        expandedIndexState.intValue = index
    }
}
