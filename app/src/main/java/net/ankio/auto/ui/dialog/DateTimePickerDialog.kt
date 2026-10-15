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
package net.ankio.auto.ui.dialog

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import net.ankio.auto.R
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.datetime.DateTimePicker
import net.ankio.auto.ui.screen.datetime.DateTimePickerState
import net.ankio.auto.ui.screen.datetime.PickerMode
import net.ankio.auto.ui.utils.ToastUtils
import java.util.Calendar

/** 日期/时间/年月/日期区间 选择弹窗（Compose 内容）；API 与旧版一致 */
class DateTimePickerDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var timeOnly = false
    private var yearMonthOnly = false
    private var rangeMode = false
    private var title: String? = null
    private var start = System.currentTimeMillis()
    private var end = start
    private var onDateTime: ((Int, Int, Int, Int, Int) -> Unit)? = null
    private var onRange: ((Long, Long) -> Unit)? = null

    fun setTimeOnly(timeOnly: Boolean) = apply { this.timeOnly = timeOnly }
    fun setYearMonthOnly(yearMonthOnly: Boolean) = apply { this.yearMonthOnly = yearMonthOnly }
    fun setRangeMode(rangeMode: Boolean) = apply { this.rangeMode = rangeMode }
    fun setTitle(title: String?) = apply { this.title = title }
    fun setOnDateTimeSelected(listener: (year: Int, month: Int, day: Int, hour: Int, minute: Int) -> Unit) = apply { onDateTime = listener }
    fun setOnDateRangeSelected(listener: (startMillis: Long, endMillis: Long) -> Unit) = apply { onRange = listener }
    fun setDateTime(year: Int, month: Int, day: Int, hour: Int, minute: Int) = apply {
        start = Calendar.getInstance().apply { set(year, month - 1, day, hour, minute, 0) }.timeInMillis
    }
    fun setDateTimeFromMillis(timeInMillis: Long) = apply { start = timeInMillis }
    fun setDateRangeFromMillis(startMillis: Long, endMillis: Long) = apply { start = startMillis; end = endMillis }

    private val mode get() = when {
        rangeMode -> PickerMode.RANGE
        yearMonthOnly -> PickerMode.YEAR_MONTH
        timeOnly -> PickerMode.TIME
        else -> PickerMode.DATE_TIME
    }

    @Composable
    override fun Content() {
        val s = remember { DateTimePickerState(mode, start, end) }
        DateTimePicker(s, title, onCancel = { dismiss() }) {
            if (s.mode == PickerMode.RANGE) {
                if (!s.rangeValid) { ToastUtils.error(ctx.getString(R.string.time_range_invalid)); return@DateTimePicker }
                onRange?.invoke(s.rangeStart, s.rangeEnd)
            } else onDateTime?.invoke(s.date.year, s.date.month, s.date.day, s.hour, s.minute)
            dismiss()
        }
    }
}
