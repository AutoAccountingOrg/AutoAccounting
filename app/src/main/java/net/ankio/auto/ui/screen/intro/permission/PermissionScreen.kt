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

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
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
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.tooling.preview.PreviewParameter
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.google.android.accessibility.selecttospeak.SelectToSpeakService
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

/**
 * 权限项数据（仅 UI 展示用，检查逻辑在 ViewModel）。
 *
 * @param iconVector    图标
 * @param titleRes      标题
 * @param descRes       描述
 * @param isRequired    是否必需
 * @param checkGranted  权限检查（需在 IO 调度）
 * @param onClick       点击授权
 */
private data class PermItem(
    val iconVector: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val isRequired: Boolean = true,
    val checkGranted: () -> Boolean,
    val onClick: () -> Unit
)

/**
 * 引导页 – 权限申请。
 *
 * 根据工作模式动态构建权限列表，点击卡片跳转系统设置授权。
 * 返回页面后自动刷新授权状态。
 */
@Composable
fun PermissionScreen(
    vm: net.ankio.auto.ui.screen.intro.IntroViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit,
    permissionVm: PermissionViewModel = viewModel()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    /* ── 根据工作模式构建权限项 ── */
    val perms = remember {
        buildList {
            add(
                PermItem(
                    iconVector = Icons.Filled.Layers,
                    titleRes = R.string.perm_overlay_title,
                    descRes = R.string.perm_overlay_desc,
                    checkGranted = { OverlayService.hasPermission() },
                    onClick = { OverlayService.startPermissionActivity(context) }
                )
            )

            if (WorkMode.isOcr()) {
                add(
                    PermItem(
                        iconVector = Icons.Filled.Accessibility,
                        titleRes = R.string.perm_ocr_perm_accessibility,
                        descRes = R.string.ocr_auth_accessibility_description,
                        isRequired = false,
                        checkGranted = {
                            SystemUtils.isAccessibilityServiceEnabled(
                                SelectToSpeakService::class.java
                            )
                        },
                        onClick = { scope.launch { OcrTools.requestPermission() } }
                    )
                )
            }

            if (!WorkMode.isXposed()) {
                add(
                    PermItem(
                        iconVector = Icons.Filled.Sms,
                        titleRes = R.string.perm_sms_title,
                        descRes = R.string.perm_sms_desc_optional,
                        isRequired = false,
                        checkGranted = { SmsReceiver.hasPermission() },
                        onClick = {
                            (context as? Activity)?.let {
                                SmsReceiver.startPermissionActivity(it)
                            }
                        }
                    )
                )
                add(
                    PermItem(
                        iconVector = Icons.Filled.Notifications,
                        titleRes = R.string.perm_notification_title,
                        descRes = R.string.perm_notification_desc_optional,
                        isRequired = false,
                        checkGranted = { NotificationService.hasPermission() },
                        onClick = { NotificationService.startPermissionActivity(context) }
                    )
                )
            } else {
                add(
                    PermItem(
                        iconVector = Icons.Filled.Extension,
                        titleRes = R.string.perm_xposed_title,
                        descRes = R.string.perm_xposed_desc,
                        checkGranted = { XposedModule.active() },
                        onClick = { ToastUtils.info(R.string.perm_xposed_tip) }
                    )
                )
            }

            add(
                PermItem(
                    iconVector = Icons.Filled.NetworkCheck,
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
                )
            )
        }
    }

    /* ── 每次 ON_RESUME 自动刷新 ── */
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionVm.refreshStates(perms.map { it.checkGranted to it.isRequired })
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    /* ── 首次加载时刷新 ── */
    DisposableEffect(perms) {
        permissionVm.refreshStates(perms.map { it.checkGranted to it.isRequired })
        onDispose { }
    }

    val expandedIndex by permissionVm.expandedIndexState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AnkioTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp)
    ) {
        ThemeText(
            text = stringResource(R.string.auth_title),
            style = AnkioTheme.textStyles.title1,
            color = AnkioTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        ThemeText(
            text = stringResource(R.string.auth_subtitle),
            style = AnkioTheme.textStyles.body1,
            color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(24.dp))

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

                val state = permissionVm.states.getOrElse(i) { PermState.MISSING_REQUIRED }
                val (stateIcon, stateTint) = when (state) {
                    PermState.GRANTED -> Icons.Filled.CheckCircle to AnkioTheme.colorScheme.primary
                    PermState.MISSING_REQUIRED -> Icons.Filled.Error to AnkioTheme.colorScheme.error
                    PermState.MISSING_OPTIONAL -> Icons.Filled.Warning to AnkioTheme.colorScheme.primary
                }

                ExpandableCard(
                    iconVector = perm.iconVector,
                    title = titleText,
                    expanded = expandedIndex == i,
                    position = cardPosition(i, perms.size),
                    onClick = {
                        if (expandedIndex == i) {
                            perm.onClick()
                            permissionVm.refreshStates(perms.map { it.checkGranted to it.isRequired })
                        } else {
                            permissionVm.setExpandedIndex(i)
                        }
                    },
                    headerTrailing = {
                        ThemeIcon(
                            imageVector = stateIcon,
                            contentDescription = null,
                            modifier = Modifier.size(24.dp),
                            tint = stateTint
                        )
                    }
                ) {
                    ThemeText(
                        text = stringResource(perm.descRes),
                        style = AnkioTheme.textStyles.body1,
                        color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                if (i < perms.lastIndex) CardGroupSpacer()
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
            ThemePrimaryButton(
                onClick = {
                    handleNext(
                        perms,
                        permissionVm.states,
                        onNext
                    )
                },
                modifier = Modifier.weight(1f)
            ) {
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

/** 必需权限全部授予才放行，可选权限缺失仅提示 */
private fun handleNext(
    perms: List<PermItem>,
    states: List<PermState>,
    onNext: () -> Unit
) {
    val requiredAllGranted = perms.indices.all { i ->
        !perms[i].isRequired || states.getOrElse(i) { PermState.MISSING_REQUIRED } == PermState.GRANTED
    }

    if (!requiredAllGranted) {
        ToastUtils.error(R.string.perm_required_not_complete)
        return
    }

    val missingOptional = perms.indices.count { i ->
        !perms[i].isRequired && states.getOrElse(i) { PermState.MISSING_OPTIONAL } != PermState.GRANTED
    }
    if (missingOptional > 0) {
        ToastUtils.info(
            autoApp.getString(R.string.perm_optional_missing_hint, missingOptional)
        )
    }

    onNext()
}

/** 权限页预览：静态示例 */
@PreviewAll
@Composable
private fun PermissionScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    val samplePerms = listOf(
        PermItem(
            Icons.Filled.Layers,
            R.string.perm_overlay_title,
            R.string.perm_overlay_desc,
            true,
            { true },
            {}
        ),
        PermItem(
            Icons.Filled.NetworkCheck,
            R.string.perm_network_title,
            R.string.perm_network_desc,
            true,
            { false },
            {}
        ),
        PermItem(
            Icons.Filled.Sms,
            R.string.perm_sms_title,
            R.string.perm_sms_desc_optional,
            false,
            { false },
            {}
        )
    )
    val sampleStates =
        listOf(PermState.GRANTED, PermState.MISSING_REQUIRED, PermState.MISSING_OPTIONAL)

    PreviewAllThemes(config) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AnkioTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(24.dp)
        ) {
            ThemeText(
                text = stringResource(R.string.auth_title),
                style = AnkioTheme.textStyles.title1,
                color = AnkioTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            ThemeText(
                text = stringResource(R.string.auth_subtitle),
                style = AnkioTheme.textStyles.body1,
                color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f)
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
                        PermState.GRANTED -> Icons.Filled.CheckCircle to AnkioTheme.colorScheme.primary
                        PermState.MISSING_REQUIRED -> Icons.Filled.Error to AnkioTheme.colorScheme.error
                        PermState.MISSING_OPTIONAL -> Icons.Filled.Warning to AnkioTheme.colorScheme.primary
                    }
                    ExpandableCard(
                        iconVector = perm.iconVector,
                        title = title,
                        expanded = i == 1,
                        position = cardPosition(i, samplePerms.size),
                        onClick = {},
                        headerTrailing = {
                            ThemeIcon(
                                imageVector = stateIcon,
                                contentDescription = null,
                                modifier = Modifier.size(24.dp),
                                tint = stateTint
                            )
                        }
                    ) {
                        ThemeText(
                            text = stringResource(perm.descRes),
                            style = AnkioTheme.textStyles.body1,
                            color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    if (i < samplePerms.lastIndex) CardGroupSpacer()
                }
            }

            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                ThemeSecondaryButton(onClick = {}, modifier = Modifier.weight(1f)) {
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
                ThemePrimaryButton(onClick = {}, modifier = Modifier.weight(1f)) {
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
}
