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

package net.ankio.auto.ui.screen.summary

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import kotlinx.coroutines.launch
import net.ankio.auto.http.api.BillAPI
import net.ankio.auto.storage.Logger
import net.ankio.auto.utils.PeriodSelector
import java.util.Calendar

/** 整月显示为"YYYY年M月"，否则显示日期区间（与旧实现一致） */
fun summaryPeriodName(start: Long, end: Long): String {
    val s = Calendar.getInstance().apply { timeInMillis = start }
    val e = Calendar.getInstance().apply { timeInMillis = end }
    val fullMonth = s.get(Calendar.DAY_OF_MONTH) == 1 &&
        e.get(Calendar.DAY_OF_MONTH) == e.getActualMaximum(Calendar.DAY_OF_MONTH)
    return if (fullMonth) "${s.get(Calendar.YEAR)}年${s.get(Calendar.MONTH) + 1}月"
    else PeriodSelector.formatRangeLabel(start, end)
}

/**
 * 消费分析报告：持有区间/隐私模式；脚本经 [runJs] 发往 WebView（就绪前为 null 时丢弃）。
 */
class SummaryViewModel(
    start: Long,
    end: Long,
    private val load: suspend (Long, Long, String) -> Map<String, Any?>? = { s, e, p -> BillAPI.summary(s, e, p) },
) : ViewModel() {

    var start by mutableStateOf(start); private set
    var end by mutableStateOf(end); private set
    var label by mutableStateOf(summaryPeriodName(start, end)); private set
    var privacy by mutableStateOf(false); private set
    var loading by mutableStateOf(false); private set

    var runJs: ((String) -> Unit)? = null
        set(value) { field = value; if (value != null) reload() }

    fun setRange(s: Long, e: Long, displayLabel: String? = null) {
        start = s; end = e
        label = displayLabel ?: summaryPeriodName(s, e)
        reload()
    }

    fun togglePrivacy() {
        privacy = !privacy
        runJs?.invoke("togglePrivacyMode($privacy)")
    }

    fun reload() {
        val js = runJs ?: return
        loading = true
        viewModelScope.launch {
            try {
                load(start, end, summaryPeriodName(start, end))?.let { js("window.setJson(${Gson().toJson(it)})") }
            } catch (e: Exception) {
                Logger.e("Failed to load consumption analysis", e)
            }
            loading = false
        }
    }
}
