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

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeText
import java.util.Locale


@Composable
fun StatusCardContent(
    vm: StatusCardViewModel = viewModel(),
    onCheckAppUpdate: () -> Unit,
    onCheckRuleUpdate: () -> Unit,
) {
    val isActive by vm.isActive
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
    )
}

@Composable
private fun StatusCardContent(
    isActive: Boolean,
    versionName: String,
    workModeName: String,
    debugMode: Boolean,
    ruleVersion: String,
    ruleUpdate: String,
    channelText: String,
    onCheckAppUpdate: () -> Unit,
    onCheckRuleUpdate: () -> Unit,
) {
    val colors = AnkioTheme.colorScheme
    val textStyles = AnkioTheme.textStyles
    val (cardBg, cardTextColor) = statusCardColors(isActive, colors)
    val statusIcon = if (isActive) Icons.Filled.CheckCircle else Icons.Filled.Error

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Left status card — must match total height of right column
        ThemeCard(
            modifier = Modifier
                .weight(0.8f)
                .fillMaxHeight(),
            containerColor = cardBg,
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Icon partially embedded into bottom-right corner
                ThemeIcon(
                    imageVector = statusIcon,
                    contentDescription = null,
                    modifier = Modifier
                        .size(80.dp)
                        .align(Alignment.BottomEnd)
                        .offset(x = 20.dp, y = 20.dp)
                        .alpha(0.3f),
                    tint = cardTextColor
                )

                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ThemeText(
                        text = if (isActive) stringResource(R.string.status_working)
                        else stringResource(R.string.status_inactive),
                        style = textStyles.title3,
                        color = cardTextColor
                    )

                    ThemeText(
                        text = workModeName.uppercase(Locale.getDefault()),
                        style = textStyles.footnote2,
                        color = if (isActive) colors.primary else colors.onPrimary,
                        modifier = Modifier
                            .background(if (isActive) colors.onPrimary else colors.primary, RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )

                    if (debugMode) {
                        ThemeText(
                            text = stringResource(R.string.debug_tag),
                            style = textStyles.footnote2,
                            color = colors.onTertiaryContainer,
                            modifier = Modifier
                                .background(
                                    colors.tertiaryContainer,
                                    RoundedCornerShape(4.dp)
                                )
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier.weight(1.2f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = colors.surfaceContainerHigh,
                onClick = onCheckAppUpdate,
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Icon partially embedded into bottom-right corner
                    ThemeIcon(
                        imageVector = Icons.Filled.Apps,
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 16.dp, y = 16.dp)
                            .alpha(0.3f),
                        tint = colors.primary
                    )
                    Column(modifier = Modifier.padding(12.dp)) {
                        ThemeText(
                            text = "v$versionName",
                            style = textStyles.headline2,
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        ThemeText(
                            text = channelText,
                            style = textStyles.body2,
                            color = colors.onSurface
                        )
                    }
                }
            }

            ThemeCard(
                modifier = Modifier.fillMaxWidth(),
                containerColor = colors.surfaceContainerHigh,
                onClick = onCheckRuleUpdate,
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Icon partially embedded into bottom-right corner
                    ThemeIcon(
                        imageVector = Icons.AutoMirrored.Filled.Rule,
                        contentDescription = null,
                        modifier = Modifier
                            .size(56.dp)
                            .align(Alignment.BottomEnd)
                            .offset(x = 16.dp, y = 16.dp)
                            .alpha(0.3f),
                        tint = colors.primary
                    )
                    Column(modifier = Modifier.padding(12.dp)) {
                        ThemeText(
                            text = ruleVersion,
                            style = textStyles.headline2,
                            color = colors.onSurface
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        ThemeText(
                            text = ruleUpdate,
                            style = textStyles.body2,
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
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

/** 状态卡配色：工作中用 primary 实底 + onPrimary 文字（保证对比度），未激活用中性卡片 + primary 文字 */
internal fun statusCardColors(isActive: Boolean, colors: net.ankio.theme.compat.ThemeColorScheme): Pair<androidx.compose.ui.graphics.Color, androidx.compose.ui.graphics.Color> =
    if (isActive) colors.primary to colors.onPrimary else colors.surfaceContainerHigh to colors.primary
