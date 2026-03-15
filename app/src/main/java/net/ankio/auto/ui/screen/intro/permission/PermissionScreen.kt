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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Accessibility
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Extension
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.tooling.preview.PreviewParameter
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import com.google.android.accessibility.selecttospeak.SelectToSpeakService
import net.ankio.auto.R
import net.ankio.auto.autoApp
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.service.CoreService
import net.ankio.auto.service.NotificationService
import net.ankio.auto.service.OverlayService
import net.ankio.auto.service.SmsReceiver
import net.ankio.auto.service.ocr.OcrTools
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.components.cardPosition
import net.ankio.auto.ui.utils.ToastUtils

/** 权限项：直接持有 VM 的 state，Screen 观察 state 变化 */
private data class PermItem(
    val state: MutableState<Boolean>,
    val iconVector: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val isRequired: Boolean = true,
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
    onBack: () -> Unit,
    onNext: () -> Unit,
    permissionVm: PermissionViewModel = viewModel()
) {
    val context = LocalContext.current

    /* ── 根据工作模式构建权限项，直接持有 VM 的 state ── */
    val perms = remember(permissionVm) {
        buildList {
            add(
                PermItem(
                    permissionVm.overlayState,
                    Icons.Filled.Layers,
                    R.string.perm_overlay_title,
                    R.string.perm_overlay_desc,
                    true,
                    { OverlayService.startPermissionActivity(context) }
                )
            )
            if (WorkMode.isOcr()) {
                add(
                    PermItem(
                        permissionVm.ocrAccessibilityState,
                        Icons.Filled.Accessibility,
                        R.string.perm_ocr_perm_accessibility,
                        R.string.ocr_auth_accessibility_description,
                        false,
                        { permissionVm.viewModelScope.launch { OcrTools.requestPermission() } }
                    )
                )
            }
            if (!WorkMode.isXposed()) {
                add(
                    PermItem(
                        permissionVm.smsState,
                        Icons.Filled.Sms,
                        R.string.perm_sms_title,
                        R.string.perm_sms_desc_optional,
                        false,
                        { (context as? Activity)?.let { SmsReceiver.startPermissionActivity(it) } }
                    )
                )
                add(
                    PermItem(
                        permissionVm.notificationState,
                        Icons.Filled.Notifications,
                        R.string.perm_notification_title,
                        R.string.perm_notification_desc_optional,
                        false,
                        { NotificationService.startPermissionActivity(context) }
                    )
                )
            } else {
                add(
                    PermItem(
                        permissionVm.xposedState,
                        Icons.Filled.Extension,
                        R.string.perm_xposed_title,
                        R.string.perm_xposed_desc,
                        true,
                        { ToastUtils.info(R.string.perm_xposed_tip) }
                    )
                )
                add(
                    PermItem(
                        permissionVm.xposedRebootState,
                        Icons.Filled.Refresh,
                        R.string.perm_xposed_reboot_title,
                        R.string.perm_xposed_reboot_desc,
                        true,
                        { ToastUtils.info(R.string.perm_xposed_reboot_tip) }
                    )
                )
            }
            add(
                PermItem(
                    permissionVm.networkState,
                    Icons.Filled.NetworkCheck,
                    R.string.perm_network_title,
                    R.string.perm_network_desc,
                    true,
                    {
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
                permissionVm.refreshAll(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    /* ── 首次加载时刷新 ── */
    DisposableEffect(perms) {
        permissionVm.refreshAll(context)
        onDispose { }
    }

    val expandedIndex by permissionVm.expandedIndexState

    PermissionScreenContent(
        perms = perms,
        expandedIndex = expandedIndex,
        onExpandedChange = { permissionVm.setExpandedIndex(it) },
        onCardClick = { i ->
            if (expandedIndex == i) {
                perms[i].onClick()
                permissionVm.refreshAll(context)
            } else {
                permissionVm.setExpandedIndex(i)
            }
        },
        onBack = onBack,
        onNextClick = { handleNext(context, perms, permissionVm, onNext) }
    )
}

/** 无状态内容层，主 Screen 与 Preview 复用 */
@Composable
private fun PermissionScreenContent(
    perms: List<PermItem>,
    expandedIndex: Int,
    onExpandedChange: (Int) -> Unit,
    onCardClick: (Int) -> Unit,
    onBack: () -> Unit,
    onNextClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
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

                val granted = perm.state.value
                val state = when {
                    granted -> PermState.GRANTED
                    perm.isRequired -> PermState.MISSING_REQUIRED
                    else -> PermState.MISSING_OPTIONAL
                }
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
                    onClick = { onCardClick(i) },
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
            ThemePrimaryButton(onClick = onNextClick, modifier = Modifier.weight(1f)) {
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

/** 必需权限全部授予才放行，可选权限缺失仅提示。LSPatch/OCR 模式下点击下一步时自动启动 CoreService。 */
private fun handleNext(
    context: Context,
    perms: List<PermItem>,
    permissionVm: PermissionViewModel,
    onNext: () -> Unit
) {
    val requiredAllGranted = perms.all { perm ->
        !perm.isRequired || perm.state.value
    }

    if (!requiredAllGranted) {
        ToastUtils.error(R.string.perm_required_not_complete)
        return
    }

    val missingOptional = perms.count { perm ->
        !perm.isRequired && !perm.state.value
    }
    if (missingOptional > 0) {
        ToastUtils.info(
            autoApp.getString(R.string.perm_optional_missing_hint, missingOptional)
        )
    }

    // LSPatch/OCR 模式：点击下一步时自动启动后台服务
    if (WorkMode.isOcrOrLSPatch() && context is Activity) {
        CoreService.start(context, null)
    }

    onNext()
}

/** 权限页预览：复用 PermissionScreenContent，传入示例权限列表 */
@PreviewAll
@Composable
private fun PermissionScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    val samplePerms = remember {
        listOf(
            PermItem(
                mutableStateOf(true),
                Icons.Filled.Layers,
                R.string.perm_overlay_title,
                R.string.perm_overlay_desc,
                true,
                {}),
            PermItem(
                mutableStateOf(false),
                Icons.Filled.NetworkCheck,
                R.string.perm_network_title,
                R.string.perm_network_desc,
                true,
                {}),
            PermItem(
                mutableStateOf(false),
                Icons.Filled.Sms,
                R.string.perm_sms_title,
                R.string.perm_sms_desc_optional,
                false,
                {})
        )
    }
    var expandedIndex by remember { mutableIntStateOf(-1) }

    PreviewAllThemes(config) {
        PermissionScreenContent(
            perms = samplePerms,
            expandedIndex = expandedIndex,
            onExpandedChange = { expandedIndex = it },
            onCardClick = { i -> if (expandedIndex == i) Unit else expandedIndex = i },
            onBack = {},
            onNextClick = {}
        )
    }
}
