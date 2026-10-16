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

package net.ankio.auto.ui.screen.home.home.cards.status

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.Chevron
import net.ankio.auto.ui.screen.common.DesignCard
import net.ankio.auto.ui.screen.common.DesignRow
import net.ankio.auto.ui.screen.common.RowDivider
import net.ankio.auto.ui.screen.common.StatusDot
import net.ankio.auto.ui.screen.common.StatusTag
import net.ankio.theme.AnkioTheme
import net.ankio.theme.DesignColors
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import net.ankio.theme.compat.ThemeText
import java.util.Locale

object StatusCardTags {
    const val STATUS = "status:row"
    const val APP = "status:app"
    const val RULE = "status:rule"
}

@Composable
fun StatusCardContent(
    vm: StatusCardViewModel = viewModel(),
    onCheckAppUpdate: () -> Unit,
    onCheckRuleUpdate: () -> Unit,
) {
    val isActive by vm.isActive
    val missingOverlay by vm.missingOverlay
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val versionName by vm.versionName
    val workMode by vm.workMode
    val debugMode by vm.debugMode
    val ruleVersion by vm.ruleVersion
    val ruleUpdate by vm.ruleUpdate
    val channelText by vm.channelText

    StatusCardContent(
        isActive = isActive,
        versionName = versionName,
        workModeName = workMode.name,
        debugMode = debugMode,
        ruleVersion = ruleVersion,
        ruleUpdate = ruleUpdate,
        channelText = channelText,
        onCheckAppUpdate = onCheckAppUpdate,
        onCheckRuleUpdate = onCheckRuleUpdate,
        missingOverlay = missingOverlay,
        onFix = {
            runCatching {
                ctx.startActivity(android.content.Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    android.net.Uri.parse("package:" + ctx.packageName)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        },
    )
}

/** 首页状态：运行中 / 运行中但缺少权限（设计稿「缺少悬浮窗…· 点击修复」）/ 未运行 */
internal enum class HomeStatus { RUNNING, MISSING_PERMISSION, INACTIVE }

internal fun homeStatus(isActive: Boolean, missingOverlay: Boolean): HomeStatus = when {
    !isActive -> HomeStatus.INACTIVE
    missingOverlay -> HomeStatus.MISSING_PERMISSION
    else -> HomeStatus.RUNNING
}

/**
 * 首页状态卡（设计稿：状态点 + 「服务运行中」+ 模式说明），
 * 下方两行保留应用版本 / 规则版本，点击分别检查更新。
 */
@Composable
internal fun StatusCardContent(
    isActive: Boolean,
    versionName: String,
    workModeName: String,
    debugMode: Boolean,
    ruleVersion: String,
    ruleUpdate: String,
    channelText: String,
    onCheckAppUpdate: () -> Unit,
    onCheckRuleUpdate: () -> Unit,
    missingOverlay: Boolean = false,
    onFix: () -> Unit = {},
) {
    val d = AnkioTheme.design
    val status = homeStatus(isActive, missingOverlay)
    val mode = workModeName.uppercase(Locale.getDefault())
    DesignCard {
        Row(
            Modifier.fillMaxWidth().testTag(StatusCardTags.STATUS)
                .then(if (status == HomeStatus.MISSING_PERMISSION) Modifier.clickable(onClick = onFix) else Modifier)
                .padding(horizontal = d.dimens.cardPadding, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusDot(statusDotColor(status == HomeStatus.RUNNING, d.colors))
            Spacer(Modifier.width(10.dp))
            androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                ThemeText(
                    stringResource(when (status) {
                        HomeStatus.RUNNING -> R.string.home_status_running
                        HomeStatus.MISSING_PERMISSION -> R.string.home_status_missing
                        HomeStatus.INACTIVE -> R.string.home_status_inactive
                    }),
                    d.type.rowTitle, d.colors.text,
                )
                ThemeText(
                    when (status) {
                        HomeStatus.RUNNING -> stringResource(R.string.home_status_running_desc, mode)
                        HomeStatus.MISSING_PERMISSION -> stringResource(R.string.home_status_missing_overlay_desc)
                        HomeStatus.INACTIVE -> stringResource(R.string.home_status_inactive_desc, mode)
                    },
                    d.type.rowSub, d.colors.muted,
                )
            }
            if (debugMode) StatusTag(stringResource(R.string.debug_tag), d.colors.warning, d.colors.warningSoft)
        }
        RowDivider()
        DesignRow(
            title = stringResource(R.string.home_status_app_version, versionName),
            subtitle = channelText,
            modifier = Modifier.testTag(StatusCardTags.APP),
            trailing = { Chevron() },
            onClick = onCheckAppUpdate,
        )
        RowDivider()
        DesignRow(
            title = stringResource(R.string.home_status_rule_version, ruleVersion),
            subtitle = ruleUpdate,
            modifier = Modifier.testTag(StatusCardTags.RULE),
            trailing = { Chevron() },
            onClick = onCheckRuleUpdate,
        )
    }
}

@PreviewAll
@Composable
private fun StatusCardPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) {
        StatusCardContent(
            isActive = true,
            versionName = "2.6.0",
            workModeName = "OCR",
            debugMode = true,
            ruleVersion = "v2026.03",
            ruleUpdate = "2026-03-16",
            channelText = "Stable",
            onCheckAppUpdate = {},
            onCheckRuleUpdate = {},
        )
    }
}

/** 状态点颜色：运行中为成功绿，未激活为警示橙（设计稿） */
internal fun statusDotColor(isActive: Boolean, colors: DesignColors): Color =
    if (isActive) colors.success else colors.warning
