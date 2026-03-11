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

package net.ankio.auto.ui.screen.intro

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.tooling.preview.PreviewParameter
import net.ankio.auto.ui.theme.PreviewAll
import net.ankio.auto.ui.theme.PreviewAllThemes
import net.ankio.auto.ui.theme.ThemePreviewConfig
import net.ankio.auto.ui.theme.ThemePreviewParameterProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.accessibility.selecttospeak.SelectToSpeakService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.ankio.auto.R
import net.ankio.auto.autoApp
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.service.NotificationService
import net.ankio.auto.service.OverlayService
import net.ankio.auto.service.SmsReceiver
import net.ankio.auto.service.ocr.OcrTools
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.components.cardPosition
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.SystemUtils
import net.ankio.auto.xposed.XposedModule
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 权限项数据。
 *
 * @param iconRes     图标 drawable 资源
 * @param titleRes    标题字符串资源
 * @param descRes     描述字符串资源
 * @param isRequired  是否为必需权限
 * @param checkGranted 权限检查（可能阻塞，需在 IO 调度）
 * @param onClick     点击授权动作
 */
private data class PermItem(
    @DrawableRes val iconRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val isRequired: Boolean = true,
    val checkGranted: () -> Boolean,
    val onClick: () -> Unit
)

/** 权限卡片的三种状态 */
private enum class PermState { GRANTED, MISSING_REQUIRED, MISSING_OPTIONAL }

/**
 * 引导页 – 权限申请页面。
 *
 * 根据工作模式动态构建权限列表，点击卡片跳转系统设置授权。
 * 返回页面后自动刷新授权状态。
 *
 * @param vm     引导页 ViewModel
 * @param onBack 返回上一页回调
 * @param onNext 进入下一页回调
 */
@Composable
fun PermissionScreen(
    vm: IntroViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    /* ── 根据工作模式构建权限项 ── */
    val perms = remember {
        buildList {
            add(
                PermItem(
                iconRes = R.drawable.ic_overlay,
                titleRes = R.string.perm_overlay_title,
                descRes = R.string.perm_overlay_desc,
                checkGranted = { OverlayService.hasPermission() },
                onClick = { OverlayService.startPermissionActivity(context) }
            ))

            if (WorkMode.isOcr()) {
                add(
                    PermItem(
                    iconRes = R.drawable.icon_proactive,
                    titleRes = R.string.perm_ocr_perm_accessibility,
                    descRes = R.string.ocr_auth_accessibility_description,
                    isRequired = false,
                    checkGranted = {
                        SystemUtils.isAccessibilityServiceEnabled(
                            SelectToSpeakService::class.java
                        )
                    },
                    onClick = { scope.launch { OcrTools.requestPermission() } }
                ))
            }

            if (!WorkMode.isXposed()) {
                add(
                    PermItem(
                    iconRes = R.drawable.ic_sms,
                    titleRes = R.string.perm_sms_title,
                    descRes = R.string.perm_sms_desc_optional,
                    isRequired = false,
                    checkGranted = { SmsReceiver.hasPermission() },
                    onClick = {
                        (context as? Activity)?.let {
                            SmsReceiver.startPermissionActivity(
                                it
                            )
                        }
                    }
                ))
                add(
                    PermItem(
                    iconRes = R.drawable.ic_notifications,
                    titleRes = R.string.perm_notification_title,
                    descRes = R.string.perm_notification_desc_optional,
                    isRequired = false,
                    checkGranted = { NotificationService.hasPermission() },
                    onClick = { NotificationService.startPermissionActivity(context) }
                ))
            } else {
                add(
                    PermItem(
                    iconRes = R.drawable.xposed_framework_icon,
                    titleRes = R.string.perm_xposed_title,
                    descRes = R.string.perm_xposed_desc,
                    checkGranted = { XposedModule.active() },
                    onClick = { ToastUtils.info(R.string.perm_xposed_tip) }
                ))
            }

            add(
                PermItem(
                iconRes = R.drawable.ic_network,
                titleRes = R.string.perm_network_title,
                descRes = R.string.perm_network_desc,
                checkGranted = {
                    ContextCompat.checkSelfPermission(
                        context, Manifest.permission.ACCESS_NETWORK_STATE
                    ) == PackageManager.PERMISSION_GRANTED
                },
                onClick = {
                    context.startActivity(
                        Intent(
                            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                            Uri.fromParts("package", context.packageName, null)
                        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                }
            ))
        }
    }

    /* ── 权限状态列表，可被 recompose 观察 ── */
    val states = remember { mutableStateListOf(*Array(perms.size) { PermState.MISSING_REQUIRED }) }

    /** 在 IO 线程批量刷新所有权限状态 */
    fun refreshStates() {
        scope.launch {
            val results = withContext(Dispatchers.IO) {
                perms.map { it.checkGranted() }
            }
            results.forEachIndexed { i, granted ->
                states[i] = when {
                    granted -> PermState.GRANTED
                    perms[i].isRequired -> PermState.MISSING_REQUIRED
                    else -> PermState.MISSING_OPTIONAL
                }
            }
        }
    }

    /* ── 每次 ON_RESUME 自动刷新（从设置页返回时触发） ── */
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refreshStates()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    /* ── 手风琴展开索引，-1 表示全部收起 ── */
    var expandedIndex by remember { mutableIntStateOf(-1) }

    /* ── UI ── */
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp)
    ) {
        /* 标题 */
        Text(
            text = stringResource(R.string.auth_title),
            style = MiuixTheme.textStyles.title1,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.auth_subtitle),
            style = MiuixTheme.textStyles.body1,
            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(24.dp))

        /* 权限卡片组（手风琴，可滚动） */
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            perms.forEachIndexed { i, perm ->
                val optionalLabel = stringResource(R.string.perm_optional)
                val titleText = if (perm.isRequired) {
                    stringResource(perm.titleRes)
                } else {
                    "${stringResource(perm.titleRes)}（$optionalLabel）"
                }

                val (stateIcon, stateTint) = when (states[i]) {
                    PermState.GRANTED -> R.drawable.ic_success to MiuixTheme.colorScheme.primary
                    PermState.MISSING_REQUIRED -> R.drawable.ic_error to MiuixTheme.colorScheme.error
                    PermState.MISSING_OPTIONAL -> R.drawable.ic_warning to MiuixTheme.colorScheme.primary
                }

                ExpandableCard(
                    iconRes = perm.iconRes,
                    title = titleText,
                    expanded = expandedIndex == i,
                    position = cardPosition(i, perms.size),
                    onClick = {
                        if (expandedIndex == i) {
                            perm.onClick()
                            refreshStates()
                        } else {
                            expandedIndex = i
                        }
                    },
                    headerTrailing = {
                        Icon(
                            painterResource(stateIcon),
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = stateTint
                        )
                    }
                ) {
                    Text(
                        text = stringResource(perm.descRes),
                        style = MiuixTheme.textStyles.body1,
                        color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                if (i < perms.lastIndex) CardGroupSpacer()
            }
        }

        Spacer(Modifier.height(24.dp))

        /* 底部按钮 */
        Row(modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = onBack,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painterResource(R.drawable.ic_arrow_back),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_back))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { handleNext(perms, states, onNext) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColorsPrimary()
            ) {
                Text(
                    stringResource(R.string.action_next),
                    color = MiuixTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    painterResource(R.drawable.ic_arrow_forward_24),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = MiuixTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

/**
 * 处理"下一步"：必需权限全部授予才放行，可选权限缺失仅提示。
 */
private fun handleNext(
    perms: List<PermItem>,
    states: List<PermState>,
    onNext: () -> Unit
) {
    val requiredAllGranted = perms.indices.all { i ->
        !perms[i].isRequired || states[i] == PermState.GRANTED
    }

    if (!requiredAllGranted) {
        ToastUtils.error(R.string.perm_required_not_complete)
        return
    }

    val missingOptional = perms.indices.count { i ->
        !perms[i].isRequired && states[i] != PermState.GRANTED
    }
    if (missingOptional > 0) {
        ToastUtils.info(
            autoApp.getString(R.string.perm_optional_missing_hint, missingOptional)
        )
    }

    onNext()
}

/** 权限页预览：静态示例展示三种权限状态（已授予/缺失必需/缺失可选），避免 PrefManager */
@PreviewAll
@Composable
private fun PermissionScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    val samplePerms = listOf(
        PermItem(
            R.drawable.ic_overlay,
            R.string.perm_overlay_title,
            R.string.perm_overlay_desc,
            true,
            { true },
            {}),
        PermItem(
            R.drawable.ic_network,
            R.string.perm_network_title,
            R.string.perm_network_desc,
            true,
            { false },
            {}),
        PermItem(
            R.drawable.ic_sms,
            R.string.perm_sms_title,
            R.string.perm_sms_desc_optional,
            false,
            { false },
            {})
    )
    val sampleStates =
        listOf(PermState.GRANTED, PermState.MISSING_REQUIRED, PermState.MISSING_OPTIONAL)

    PreviewAllThemes(config) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MiuixTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(24.dp)
        ) {
            Text(
                text = stringResource(R.string.auth_title),
                style = MiuixTheme.textStyles.title1,
                color = MiuixTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.auth_subtitle),
                style = MiuixTheme.textStyles.body1,
                color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(24.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                samplePerms.forEachIndexed { i, perm ->
                    val optionalLabel = stringResource(R.string.perm_optional)
                    val title = if (perm.isRequired) stringResource(perm.titleRes)
                    else "${stringResource(perm.titleRes)}（$optionalLabel）"
                    val (stateIcon, stateTint) = when (sampleStates[i]) {
                        PermState.GRANTED -> R.drawable.ic_success to MiuixTheme.colorScheme.primary
                        PermState.MISSING_REQUIRED -> R.drawable.ic_error to MiuixTheme.colorScheme.error
                        PermState.MISSING_OPTIONAL -> R.drawable.ic_warning to MiuixTheme.colorScheme.primary
                    }
                    ExpandableCard(
                        iconRes = perm.iconRes,
                        title = title,
                        expanded = i == 1,
                        position = cardPosition(i, samplePerms.size),
                        onClick = {},
                        headerTrailing = {
                            Icon(
                                painterResource(stateIcon),
                                null,
                                Modifier.size(24.dp),
                                tint = stateTint
                            )
                        }
                    ) {
                        Text(
                            stringResource(perm.descRes),
                            style = MiuixTheme.textStyles.body1,
                            color = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    if (i < samplePerms.lastIndex) CardGroupSpacer()
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Button(onClick = {}, modifier = Modifier.weight(1f)) {
                    Icon(
                        painterResource(R.drawable.ic_arrow_back),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.action_back))
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = {},
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColorsPrimary()
                ) {
                    Text(
                        stringResource(R.string.action_next),
                        color = MiuixTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        painterResource(R.drawable.ic_arrow_forward_24),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = MiuixTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
