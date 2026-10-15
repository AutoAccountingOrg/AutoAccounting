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
package net.ankio.auto.ui.screen.currencyselect

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCheckbox
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField
import org.ezbook.server.constant.Currency
import org.ezbook.server.db.model.CurrencyModel
import java.util.Locale

object CurrencySelectorTags {
    const val OK = "cursel_ok"
    const val SEARCH = "cursel_search"
    fun row(code: String) = "cursel:$code"
}

fun formatRate(rate: Double): String = when {
    rate >= 100 -> String.format(Locale.getDefault(), "%.0f", rate)
    rate >= 1 -> String.format(Locale.getDefault(), "%.2f", rate)
    else -> String.format(Locale.getDefault(), "%.4f", rate)
}

private val currencyMap by lazy { Currency.entries.associateBy { it.name } }

/**
 * 币种选择状态。[load] 返回 code→汇率模型；[filterCodes] 非空时只显示这些（缺失汇率的补默认模型）。
 * [nameOf] 用于按本地化名称搜索。
 */
class CurrencySelectorState(
    val single: Boolean,
    val base: String,
    selected: Set<String>,
    private val filterCodes: Set<String>?,
    private val nameOf: (String) -> String?,
    private val load: suspend () -> Map<String, CurrencyModel>?,
) {
    var loading by mutableStateOf(true); private set
    var error by mutableStateOf(false); private set
    var models by mutableStateOf<List<CurrencyModel>>(emptyList()); private set
    var selected by mutableStateOf(selected); private set
    var query by mutableStateOf("")

    suspend fun refresh() {
        loading = true
        val all = runCatching { load() }.getOrNull()
        error = all.isNullOrEmpty()
        models = when {
            all.isNullOrEmpty() -> emptyList()
            filterCodes.isNullOrEmpty() -> all.values.toList()
            else -> filterCodes.map { all[it] ?: CurrencyModel(code = it) }
        }
        loading = false
    }

    /** 搜索过滤后，已选的排在前面 */
    val visible: List<CurrencyModel>
        get() {
            val q = query.trim().lowercase()
            val f = if (q.isEmpty()) models else models.filter {
                it.code.lowercase().contains(q) || nameOf(it.code)?.lowercase()?.contains(q) == true
            }
            return f.sortedByDescending { it.code in selected }
        }

    fun toggle(code: String) { selected = if (code in selected) selected - code else selected + code }
    fun result(): List<CurrencyModel> = models.filter { it.code in selected }
    fun showRate(m: CurrencyModel) = base.isNotEmpty() && m.code != base && m.rate > 0
}

@Composable
fun CurrencySelector(state: CurrencySelectorState, onResult: (List<CurrencyModel>) -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    val ctx = LocalContext.current
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeTextField(value = state.query, onValueChange = { state.query = it },
            modifier = Modifier.fillMaxWidth().testTag(CurrencySelectorTags.SEARCH),
            label = stringResource(R.string.search_currency_hint), placeholder = "")
        val list = state.visible
        when {
            state.loading -> ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            list.isEmpty() -> EmptyHint()
            else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                items(list, key = { it.code }) { m ->
                    val cur = currencyMap[m.code]
                    Row(
                        Modifier.fillMaxWidth().testTag(CurrencySelectorTags.row(m.code))
                            .clickable { if (state.single) onResult(listOf(m)) else state.toggle(m.code) }
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        UrlIcon(cur?.iconUrl(), R.drawable.float_money, Modifier.size(32.dp))
                        Column(Modifier.weight(1f)) {
                            ThemeText(m.code, t.body1, c.onSurface)
                            ThemeText(cur?.name(ctx) ?: m.code, t.footnote1, c.onSurfaceVariant)
                        }
                        if (state.showRate(m)) ThemeText(stringResource(R.string.approximate_rate_format, formatRate(m.rate), state.base), t.body2, c.primary)
                        if (!state.single) ThemeCheckbox(checked = m.code in state.selected, onCheckedChange = { state.toggle(m.code) })
                    }
                }
            }
        }
        if (!state.single) ThemePrimaryButton({ onResult(state.result()) }, stringResource(R.string.btn_confirm),
            Modifier.fillMaxWidth().testTag(CurrencySelectorTags.OK))
    }
}
