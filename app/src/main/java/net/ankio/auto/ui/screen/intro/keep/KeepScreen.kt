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

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RocketLaunch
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.components.cardPosition
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider

/**
 * 引导页 – 后台保活相关权限。
 *
 * 根据工作模式动态构建保活项：电池优化、自启动、任务锁定、通知权限。
 * Xposed 模式跳过电池优化和任务锁定。
 */
@Composable
fun KeepScreen(
    onBack: () -> Unit,
    onNext: () -> Unit,
    keepVm: KeepViewModel = viewModel()
) {
    val context = LocalContext.current
    val items = remember(keepVm, context) { keepVm.buildItems(context) }
    val expandedIndex by keepVm.expandedIndexState

    KeepScreenContent(
        items = items,
        expandedIndex = expandedIndex,
        onExpandedChange = { keepVm.setExpandedIndex(it) },
        onBack = onBack,
        onNext = onNext
    )
}

/** 无状态内容层，主 Screen 与 Preview 复用 */
@Composable
private fun KeepScreenContent(
    items: List<KeepItem>,
    expandedIndex: Int = -1,
    onExpandedChange: (Int) -> Unit = {},
    onBack: () -> Unit,
    onNext: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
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
                        if (expandedIndex == i) item.onClick()
                        else onExpandedChange(i)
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

/** 保活页预览：复用 KeepScreenContent，传入示例保活项 */
@PreviewAll
@Composable
private fun KeepScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    val sampleItems = remember {
        listOf(
            KeepItem(
                Icons.Filled.BatteryChargingFull,
                R.string.keepalive_battery_title,
                R.string.keepalive_battery_desc,
                {}),
            KeepItem(
                Icons.Filled.RocketLaunch,
                R.string.keepalive_autostart_title,
                R.string.keepalive_autostart_desc,
                {}),
            KeepItem(
                Icons.Filled.Lock,
                R.string.keepalive_tasklock_title,
                R.string.keepalive_tasklock_desc,
                {}),
            KeepItem(
                Icons.Filled.Notifications,
                R.string.keepalive_notification_title,
                R.string.keepalive_notification_desc,
                {})
        )
    }
    var expandedIndex by remember { mutableIntStateOf(-1) }
    PreviewAllThemes(config) {
        KeepScreenContent(
            items = sampleItems,
            expandedIndex = expandedIndex,
            onExpandedChange = { expandedIndex = it },
            onBack = {},
            onNext = {}
        )
    }
}
