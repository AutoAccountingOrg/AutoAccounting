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

package net.ankio.auto.ui.screen.home.home.cards.month

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Sync
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.auto.utils.BillTool
import net.ankio.theme.AnkioTheme
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import net.ankio.theme.compat.ButtonGroupPosition
import net.ankio.theme.compat.ThemeButtonGroup
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeGroupButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeText

@Composable
fun MonthlyCardContent(
    vm: MonthlyCardViewModel = viewModel(),
    onNavigateToAiSummary: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onSyncBills: () -> Unit = { BillTool.syncBills() },
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        vm.refresh()
    }

    MonthlyCardContent(
        incomeAmount = vm.incomeAmount,
        expenseAmount = vm.expenseAmount,
        isExpenseRed = vm.isExpenseRed,
        isIncomeUp = vm.isIncomeUp,
        showAiButton = vm.showAiButton,
        showSyncButton = vm.showSyncButton,
        onTogglePrivacy = { vm.togglePrivacy() },
        onNavigateToAiSummary = onNavigateToAiSummary,
        onNavigateToStatistics = onNavigateToStatistics,
        onSyncBills = onSyncBills,
    )
}

@Composable
private fun MonthlyCardContent(
    incomeAmount: String,
    expenseAmount: String,
    isExpenseRed: Boolean,
    isIncomeUp: Boolean,
    showAiButton: Boolean,
    showSyncButton: Boolean,
    onTogglePrivacy: () -> Unit,
    onNavigateToAiSummary: () -> Unit,
    onNavigateToStatistics: () -> Unit,
    onSyncBills: () -> Unit,
) {
    val colors = AnkioTheme.colorScheme
    val textStyles = AnkioTheme.textStyles
    val buttonContentColor = colors.onSurface
    val incomeColor = if (isExpenseRed) colors.semantic.success.text else colors.semantic.error.text
    val expenseColor =
        if (isExpenseRed) colors.semantic.error.text else colors.semantic.success.text
    val incomeIcon =
        if (isIncomeUp) Icons.AutoMirrored.Filled.TrendingUp else Icons.AutoMirrored.Filled.TrendingDown
    val expenseIcon =
        if (isIncomeUp) Icons.AutoMirrored.Filled.TrendingDown else Icons.AutoMirrored.Filled.TrendingUp

    ThemeCard(
        modifier = Modifier.fillMaxWidth(),
        containerColor = colors.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onTogglePrivacy),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MonthlyAmountItem(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.month_income),
                    amount = incomeAmount,
                    color = incomeColor,
                    icon = incomeIcon,
                )
                MonthlyAmountItem(
                    modifier = Modifier.weight(1f),
                    title = stringResource(R.string.month_expense),
                    amount = expenseAmount,
                    color = expenseColor,
                    icon = expenseIcon,
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Compute connected-button positions based on which buttons are visible
            val statsPos = when {
                showAiButton && showSyncButton -> ButtonGroupPosition.Middle
                showAiButton -> ButtonGroupPosition.End
                showSyncButton -> ButtonGroupPosition.Start
                else -> ButtonGroupPosition.Solo
            }

            ThemeButtonGroup(modifier = Modifier.fillMaxWidth()) {
                if (showAiButton) {
                    ThemeGroupButton(
                        onClick = onNavigateToAiSummary,
                        modifier = Modifier.weight(1f),
                        position = ButtonGroupPosition.Start,
                    ) {
                        ThemeIcon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = buttonContentColor,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        ThemeText(
                            text = stringResource(R.string.btn_ai_analysis),
                            style = textStyles.button,
                            color = buttonContentColor,
                        )
                    }
                }

                ThemeGroupButton(
                    onClick = onNavigateToStatistics,
                    modifier = Modifier.weight(1f),
                    position = statsPos,
                ) {
                    ThemeIcon(
                        imageVector = Icons.Filled.Analytics,
                        contentDescription = null,
                        tint = buttonContentColor,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    ThemeText(
                        text = stringResource(R.string.btn_bill_statistics),
                        style = textStyles.button,
                        color = buttonContentColor,
                    )
                }

                if (showSyncButton) {
                    ThemeGroupButton(
                        onClick = onSyncBills,
                        modifier = Modifier.weight(1f),
                        position = ButtonGroupPosition.End,
                    ) {
                        ThemeIcon(
                            imageVector = Icons.Filled.Sync,
                            contentDescription = null,
                            tint = buttonContentColor,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        ThemeText(
                            text = stringResource(R.string.btn_bill_sync),
                            style = textStyles.button,
                            color = buttonContentColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthlyAmountItem(
    modifier: Modifier = Modifier,
    title: String,
    amount: String,
    color: Color,
    icon: ImageVector,
) {
    val colors = AnkioTheme.colorScheme
    val textStyles = AnkioTheme.textStyles

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .background(color.copy(alpha = 0.14f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ThemeIcon(
                imageVector = icon,
                contentDescription = title,
                modifier = Modifier.size(24.dp),
                tint = color,
            )
        }

        Column(
            modifier = Modifier.align(Alignment.CenterVertically),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            ThemeText(
                text = title,
                style = textStyles.footnote1,
                color = colors.onSurfaceVariant,
            )
            ThemeText(
                text = amount,
                style = textStyles.headline1.copy(
                    fontSize = (textStyles.headline1.fontSize.value + 2f).sp
                ),
                color = color,
            )
        }
    }
}


@PreviewAll
@Composable
private fun MonthlyCardPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) {
        MonthlyCardContent(
            incomeAmount = "170235.90",
            expenseAmount = "800000000000000000900.00",
            isExpenseRed = true,
            isIncomeUp = true,
            showAiButton = true,
            showSyncButton = true,
            onTogglePrivacy = {},
            onNavigateToAiSummary = {},
            onNavigateToStatistics = {},
            onSyncBills = {},
        )
    }
}