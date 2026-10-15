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

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.NetworkCheck
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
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
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.testTag
import net.ankio.auto.ui.screen.common.StatusTag
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.components.cardPosition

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
    val perms = remember { permissionVm.buildPerms() }

    /* 每次 ON_RESUME 自动刷新 */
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
    LaunchedEffect(Unit) {
        permissionVm.refreshAll(context)
    }

    val expandedIndex by permissionVm.expandedIndexState

    PermissionScreenContent(
        modeName = net.ankio.auto.utils.PrefManager.workMode.name,
        perms = perms,
        expandedIndex = expandedIndex,
        onExpandedChange = { permissionVm.setExpandedIndex(it) },
        onCardClick = { i ->
            if (expandedIndex == i) {
                permissionVm.onPermAction(context, perms[i])
            } else {
                permissionVm.setExpandedIndex(i)
            }
        },
        onBack = onBack,
        onNextClick = { permissionVm.handleNext(context, perms, onNext) }
    )
}

object PermissionTags {
    const val MODE = "perm:mode"
    const val PROGRESS = "perm:progress"
    fun state(i: Int) = "perm:state:$i"
}

/** 无状态内容层，主 Screen 与 Preview 复用 */
@Composable
internal fun PermissionScreenContent(
    /** 当前工作模式（引导中所选），权限清单随之变化，页头明示 */
    modeName: String,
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
        val d = AnkioTheme.design
        ThemeText(
            text = stringResource(R.string.auth_title),
            style = d.type.pageTitle,
            color = d.colors.text
        )
        Spacer(Modifier.height(8.dp))
        // 设计稿：按所选模式说明需要的权限，并显示完成进度
        Row(verticalAlignment = Alignment.CenterVertically) {
            StatusTag(
                stringResource(R.string.auth_mode_tag, modeName.uppercase()), d.colors.accent, d.colors.accentSoft,
                Modifier.testTag(PermissionTags.MODE),
            )
            Spacer(Modifier.width(8.dp))
            val done = perms.count { it.state.value }
            ThemeText(stringResource(R.string.auth_progress, done, perms.size), d.type.rowSub, d.colors.muted,
                modifier = Modifier.testTag(PermissionTags.PROGRESS))
        }
        Spacer(Modifier.height(8.dp))
        ThemeText(
            text = stringResource(R.string.auth_subtitle),
            style = d.type.body,
            color = d.colors.muted
        )
        Spacer(Modifier.height(20.dp))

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
                        // 设计稿状态胶囊：已授权（绿）/ 必需（橙）/ 可选（中性）
                        val d = AnkioTheme.design
                        when (state) {
                            PermState.GRANTED -> StatusTag(stringResource(R.string.perm_state_granted), d.colors.success, d.colors.successSoft, Modifier.testTag(PermissionTags.state(i)))
                            PermState.MISSING_REQUIRED -> StatusTag(stringResource(R.string.perm_state_required), d.colors.warning, d.colors.warningSoft, Modifier.testTag(PermissionTags.state(i)))
                            PermState.MISSING_OPTIONAL -> StatusTag(stringResource(R.string.perm_optional), d.colors.muted, d.colors.bg, Modifier.testTag(PermissionTags.state(i)))
                        }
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
                true
            ),
            PermItem(
                mutableStateOf(false),
                Icons.Filled.NetworkCheck,
                R.string.perm_network_title,
                R.string.perm_network_desc,
                true
            ),
            PermItem(
                mutableStateOf(false),
                Icons.Filled.Sms,
                R.string.perm_sms_title,
                R.string.perm_sms_desc_optional,
                false
            )
        )
    }
    var expandedIndex by remember { mutableIntStateOf(-1) }

    PreviewAllThemes(config) {
        PermissionScreenContent(
            modeName = "Xposed",
            perms = samplePerms,
            expandedIndex = expandedIndex,
            onExpandedChange = { expandedIndex = it },
            onCardClick = { i -> if (expandedIndex == i) Unit else expandedIndex = i },
            onBack = {},
            onNextClick = {}
        )
    }
}
