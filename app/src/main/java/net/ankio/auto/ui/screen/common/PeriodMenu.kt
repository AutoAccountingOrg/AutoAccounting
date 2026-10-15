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

package net.ankio.auto.ui.screen.common

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import net.ankio.auto.R
import net.ankio.auto.utils.PeriodSelector
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeListPopupColumn
import net.ankio.theme.compat.ThemeListPopupItem
import net.ankio.theme.compat.ThemeSuperListPopup

/** 周期选择（替代 PeriodSelector.show 的 View 锚点弹窗）；自定义区间仍走旧日期弹窗 */
@Composable
fun PeriodMenuButton(
    start: Long,
    end: Long,
    onSelected: (Long, Long, String) -> Unit,
    anchor: (@Composable (open: () -> Unit) -> Unit)? = null,
) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    val options = listOf(
        R.string.period_last_week to PeriodSelector.Period.LAST_WEEK,
        R.string.period_last_30_days to PeriodSelector.Period.LAST_30_DAYS,
        R.string.period_this_month to PeriodSelector.Period.THIS_MONTH,
        R.string.period_last_year to PeriodSelector.Period.LAST_YEAR,
        R.string.period_this_year to PeriodSelector.Period.THIS_YEAR,
        R.string.period_custom_range to PeriodSelector.Period.CUSTOM,
    )
    Box {
        if (anchor != null) anchor { open = true }
        else ThemeIconButton(onClick = { open = true }, modifier = Modifier.testTag("period_menu")) {
            ThemeIcon(R.drawable.ic_date_range, stringResource(R.string.period_custom_range), tint = AnkioTheme.colorScheme.onSurface)
        }
        ThemeSuperListPopup(show = open, onDismissRequest = { open = false }) {
            ThemeListPopupColumn {
                options.forEach { (label, p) ->
                    ThemeListPopupItem(text = stringResource(label), onClick = {
                        open = false
                        if (p == PeriodSelector.Period.CUSTOM) {
                            PeriodSelector.showCustomRangePicker(ctx, start, end, onSelected)
                        } else {
                            val d = PeriodSelector.calculatePeriodData(ctx, p)
                            onSelected(d.startTime, d.endTime, d.displayName)
                        }
                    })
                }
            }
        }
    }
}
