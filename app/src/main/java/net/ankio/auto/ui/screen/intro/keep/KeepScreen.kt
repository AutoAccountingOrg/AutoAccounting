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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RocketLaunch
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.components.cardPosition
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider

/** 保活项数据 */
private data class KeepItem(
    val iconVector: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val onClick: () -> Unit
)

/**
 * 引导页 – 后台保活相关权限。
 *
 * 根据工作模式动态构建保活项：电池优化、自启动、任务锁定、通知权限。
 * Xposed 模式跳过电池优化和任务锁定。
 */
@Composable
fun KeepScreen(
    vm: net.ankio.auto.ui.screen.intro.IntroViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit,
    keepVm: KeepViewModel = viewModel()
) {
    val expandedIndex by keepVm.expandedIndexState
    KeepScreenContent(
        isXposed = WorkMode.isXposed(),
        expandedIndex = expandedIndex,
        onExpandedChange = { keepVm.setExpandedIndex(it) },
        onBack = onBack,
        onNext = onNext
    )
}

/**
 * 无状态内容层，可直接预览。
 */
@Composable
private fun KeepScreenContent(
    isXposed: Boolean = WorkMode.isXposed(),
    expandedIndex: Int = -1,
    onExpandedChange: (Int) -> Unit = {},
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val context = LocalContext.current

    val items = remember(isXposed) {
        buildList {
            if (!isXposed) {
                add(
                    KeepItem(
                        iconVector = Icons.Filled.BatteryChargingFull,
                        titleRes = R.string.keepalive_battery_title,
                        descRes = R.string.keepalive_battery_desc,
                        onClick = { openBatteryOptimizationPage(context) }
                    )
                )
            }
            add(
                KeepItem(
                    iconVector = Icons.Filled.RocketLaunch,
                    titleRes = R.string.keepalive_autostart_title,
                    descRes = R.string.keepalive_autostart_desc,
                    onClick = { openAutoStartPage(context) }
                )
            )
            if (!isXposed) {
                add(
                    KeepItem(
                        iconVector = Icons.Filled.Lock,
                        titleRes = R.string.keepalive_tasklock_title,
                        descRes = R.string.keepalive_tasklock_desc,
                        onClick = { showTaskLockGuide() }
                    )
                )
            }
            add(
                KeepItem(
                    iconVector = Icons.Filled.Notifications,
                    titleRes = R.string.keepalive_notification_title,
                    descRes = R.string.keepalive_notification_desc,
                    onClick = { openNotificationSettings(context) }
                )
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AnkioTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp)
    ) {
        ThemeText(
            text = stringResource(R.string.keepalive_title),
            style = AnkioTheme.textStyles.title1,
            color = AnkioTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        ThemeText(
            text = stringResource(R.string.keepalive_subtitle),
            style = AnkioTheme.textStyles.body1,
            color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            items.forEachIndexed { i, item ->
                ExpandableCard(
                    iconVector = item.iconVector,
                    title = stringResource(item.titleRes),
                    expanded = expandedIndex == i,
                    position = cardPosition(i, items.size),
                    onClick = {
                        if (expandedIndex == i) {
                            item.onClick()
                        } else {
                            onExpandedChange(i)
                        }
                    }
                ) {
                    ThemeText(
                        text = stringResource(item.descRes),
                        style = AnkioTheme.textStyles.body1,
                        color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                if (i < items.lastIndex) CardGroupSpacer()
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            ThemeSecondaryButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                ThemeIcon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = AnkioTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                ThemeText(
                    text = stringResource(R.string.action_back),
                    style = AnkioTheme.textStyles.button,
                    color = AnkioTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(8.dp))
            ThemePrimaryButton(onClick = onNext, modifier = Modifier.weight(1f)) {
                ThemeText(
                    text = stringResource(R.string.action_next),
                    style = AnkioTheme.textStyles.button,
                    color = AnkioTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                ThemeIcon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = AnkioTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

@SuppressLint("BatteryLife")
private fun openBatteryOptimizationPage(ctx: Context) {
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

private fun openAutoStartPage(ctx: Context) {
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
                )
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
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

/** 保活页预览 */
@PreviewAll
@Composable
private fun KeepScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    var expandedIndex by remember { mutableIntStateOf(-1) }
    PreviewAllThemes(config) {
        KeepScreenContent(
            isXposed = false,
            expandedIndex = expandedIndex,
            onExpandedChange = { expandedIndex = it },
            onBack = {},
            onNext = {}
        )
    }
}
