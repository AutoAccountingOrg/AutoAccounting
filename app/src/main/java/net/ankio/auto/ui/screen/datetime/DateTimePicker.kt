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
package net.ankio.auto.ui.screen.datetime

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import java.util.Calendar

enum class PickerMode { DATE_TIME, TIME, YEAR_MONTH, RANGE }

object DateTimePickerTags {
    const val OK = "dtp_ok"
    const val CANCEL = "dtp_cancel"
    fun up(f: String) = "dtp_up_$f"
    fun down(f: String) = "dtp_down_$f"
    fun value(f: String) = "dtp_val_$f"
}

fun daysInMonth(year: Int, month: Int): Int =
    Calendar.getInstance().apply { clear(); set(year, month - 1, 1) }.getActualMaximum(Calendar.DAY_OF_MONTH)

/** 循环步进：超出 [min,max] 时回绕 */
fun wrap(v: Int, min: Int, max: Int): Int = if (v > max) min else if (v < min) max else v

/** 一个日期（年/月/日），日随年月变化自动钳制 */
class DateParts(y: Int, m: Int, d: Int) {
    var year by mutableIntStateOf(y); private set
    var month by mutableIntStateOf(m); private set
    var day by mutableIntStateOf(d); private set

    fun stepYear(by: Int) { year = (year + by).coerceIn(1900, 2100); clampDay() }
    fun stepMonth(by: Int) { month = wrap(month + by, 1, 12); clampDay() }
    fun stepDay(by: Int) { day = wrap(day + by, 1, daysInMonth(year, month)) }
    private fun clampDay() { day = day.coerceAtMost(daysInMonth(year, month)) }

    fun millis(h: Int, mi: Int, s: Int, ms: Int): Long =
        Calendar.getInstance().apply { set(year, month - 1, day, h, mi, s); set(Calendar.MILLISECOND, ms) }.timeInMillis
}

class DateTimePickerState(val mode: PickerMode, start: Long, end: Long) {
    private fun cal(t: Long) = Calendar.getInstance().apply { timeInMillis = t }
    val date = cal(start).let { DateParts(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH)) }
    val endDate = cal(end).let { DateParts(it.get(Calendar.YEAR), it.get(Calendar.MONTH) + 1, it.get(Calendar.DAY_OF_MONTH)) }
    var hour by mutableIntStateOf(cal(start).get(Calendar.HOUR_OF_DAY)); private set
    var minute by mutableIntStateOf(cal(start).get(Calendar.MINUTE)); private set

    fun stepHour(by: Int) { hour = wrap(hour + by, 0, 23) }
    fun stepMinute(by: Int) { minute = wrap(minute + by, 0, 59) }

    val rangeStart get() = date.millis(0, 0, 0, 0)
    val rangeEnd get() = endDate.millis(23, 59, 59, 999)
    val rangeValid get() = rangeEnd >= rangeStart
}

@Composable
private fun Stepper(field: String, label: String, value: String, onStep: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        ThemeText(label, t.footnote1, c.onSurfaceVariant)
        ThemeIcon(Icons.Filled.KeyboardArrowUp, null, Modifier.testTag(DateTimePickerTags.up(field)).clickable { onStep(1) }.padding(4.dp), tint = c.primary)
        ThemeText(value, t.title3, c.onSurface, Modifier.testTag(DateTimePickerTags.value(field)))
        ThemeIcon(Icons.Filled.KeyboardArrowDown, null, Modifier.testTag(DateTimePickerTags.down(field)).clickable { onStep(-1) }.padding(4.dp), tint = c.primary)
    }
}

@Composable
private fun DateRow(p: DateParts, prefix: String, showDay: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        Stepper("${prefix}y", stringResource(R.string.picker_year), p.year.toString(), p::stepYear)
        Stepper("${prefix}m", stringResource(R.string.picker_month), "%02d".format(p.month), p::stepMonth)
        if (showDay) Stepper("${prefix}d", stringResource(R.string.picker_day), "%02d".format(p.day), p::stepDay)
    }
}

@Composable
fun DateTimePicker(state: DateTimePickerState, title: String?, onCancel: () -> Unit, onConfirm: () -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!title.isNullOrEmpty()) ThemeText(title, t.title3, c.onSurface)
        when (state.mode) {
            PickerMode.RANGE -> {
                ThemeText(stringResource(R.string.select_start_date), t.body2, c.onSurfaceVariant)
                DateRow(state.date, "", true)
                ThemeText(stringResource(R.string.select_end_date), t.body2, c.onSurfaceVariant)
                DateRow(state.endDate, "e", true)
            }
            PickerMode.YEAR_MONTH -> DateRow(state.date, "", false)
            PickerMode.TIME, PickerMode.DATE_TIME -> {
                if (state.mode == PickerMode.DATE_TIME) DateRow(state.date, "", true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    Stepper("h", stringResource(R.string.picker_hour), "%02d".format(state.hour), state::stepHour, Modifier.width(96.dp))
                    Stepper("mi", ":", "%02d".format(state.minute), state::stepMinute, Modifier.width(96.dp))
                }
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeSecondaryButton(onClick = onCancel, text = stringResource(R.string.btn_cancel), modifier = Modifier.weight(1f).testTag(DateTimePickerTags.CANCEL))
            ThemePrimaryButton(onClick = onConfirm, text = stringResource(R.string.ok), modifier = Modifier.weight(1f).testTag(DateTimePickerTags.OK))
        }
    }
}
