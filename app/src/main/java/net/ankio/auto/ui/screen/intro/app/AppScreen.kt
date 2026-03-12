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

package net.ankio.auto.ui.screen.intro.app

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import net.ankio.auto.R
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.adapter.IAppAdapter
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.components.cardPosition
import net.ankio.auto.utils.CustomTabsHelper
import net.ankio.auto.utils.isAppInstalled
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import androidx.core.net.toUri

/**
 * 引导页 – 记账应用选择。
 *
 * 根据 AppAdapterManager 构建应用列表，支持 URL 图标与本地图标。
 * 展开即选中，点击已选卡片可打开未安装应用的官网链接。
 */
@Composable
fun AppScreen(
    vm: net.ankio.auto.ui.screen.intro.IntroViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit,
    appVm: AppViewModel = viewModel()
) {
    val context = LocalContext.current
    val selectedIndex by appVm.selectedIndexState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AnkioTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp)
    ) {
        ThemeText(
            text = stringResource(R.string.select_ledger_title),
            style = AnkioTheme.textStyles.title1,
            color = AnkioTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        ThemeText(
            text = stringResource(R.string.select_ledger_subtitle),
            style = AnkioTheme.textStyles.body1,
            color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            appVm.apps.forEachIndexed { i, app ->
                ExpandableCard(
                    iconVector = Icons.Filled.AccountBalance,
                    title = app.name,
                    expanded = selectedIndex == i,
                    position = cardPosition(i, appVm.apps.size),
                    onClick = {
                        if (selectedIndex == i) {
                            if (!context.isAppInstalled(app.pkg) && app.link.isNotEmpty()) {
                                CustomTabsHelper.launchUrl(context, app.link.toUri())
                            }
                        } else {
                            appVm.selectApp(i)
                        }
                    },
                    iconContent = {
                        if (app.icon.startsWith("http")) {
                            AsyncImage(
                                model = app.icon,
                                contentDescription = null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(R.drawable.ic_launcher),
                                contentDescription = null,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                ) {
                    ThemeText(
                        text = app.desc,
                        style = AnkioTheme.textStyles.body1,
                        color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                if (i < appVm.apps.lastIndex) CardGroupSpacer()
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
                    appVm.selectApp(selectedIndex)
                    onNext()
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

/** 记账应用选择页预览 */
@PreviewAll
@Composable
private fun AppScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    val sampleApps = AppAdapterManager.adapterList()
    var selectedIndex by remember { mutableIntStateOf(0) }
    PreviewAllThemes(config) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AnkioTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(24.dp)
        ) {
            ThemeText(
                text = stringResource(R.string.select_ledger_title),
                style = AnkioTheme.textStyles.title1,
                color = AnkioTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            ThemeText(
                text = stringResource(R.string.select_ledger_subtitle),
                style = AnkioTheme.textStyles.body1,
                color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                sampleApps.forEachIndexed { i, app ->
                    ExpandableCard(
                        iconVector = Icons.Filled.AccountBalance,
                        title = app.name,
                        expanded = selectedIndex == i,
                        position = cardPosition(i, sampleApps.size),
                        onClick = { selectedIndex = i },
                        iconContent = {
                            if (app.icon.startsWith("http")) {
                                AsyncImage(
                                    model = app.icon,
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            } else {
                                Image(
                                    painter = painterResource(R.drawable.ic_launcher),
                                    contentDescription = null,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }
                    ) {
                        ThemeText(
                            text = app.desc,
                            style = AnkioTheme.textStyles.body1,
                            color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    if (i < sampleApps.lastIndex) CardGroupSpacer()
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
