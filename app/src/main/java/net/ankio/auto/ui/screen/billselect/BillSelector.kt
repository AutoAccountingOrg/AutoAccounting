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
package net.ankio.auto.ui.screen.billselect

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCheckbox
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.db.model.BookBillModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object BillSelectorTags {
    const val OK = "billsel_ok"
    fun row(id: String) = "billsel:$id"
}

/** 账单（报销/退款关联）选择状态；[multiple]=false 为单选 */
class BillSelectorState(val multiple: Boolean, initial: List<String>, private val load: suspend () -> List<BookBillModel>) {
    var loading by mutableStateOf(true); private set
    var bills by mutableStateOf<List<BookBillModel>>(emptyList()); private set
    var selected by mutableStateOf(initial.toList()); private set

    /** 加载后剔除已不存在的选中 id */
    suspend fun refresh() {
        loading = true
        bills = runCatching { load() }.getOrDefault(emptyList())
        val ids = bills.map { it.remoteId }.toSet()
        selected = selected.filter { it in ids }
        loading = false
    }

    fun toggle(id: String) {
        selected = when {
            id in selected -> selected - id
            multiple -> selected + id
            else -> listOf(id)
        }
    }
}

@Composable
fun BillSelector(state: BillSelectorState, onConfirm: (List<String>) -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            state.loading -> ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.bills.isEmpty() -> EmptyHint()
            else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 460.dp)) {
                items(state.bills, key = { it.remoteId }) { b ->
                    Row(Modifier.fillMaxWidth().testTag(BillSelectorTags.row(b.remoteId)).clickable { state.toggle(b.remoteId) }
                        .padding(vertical = 8.dp, horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(Modifier.weight(1f)) {
                            ThemeText(b.category, t.body1, c.onSurface)
                            ThemeText(fmt.format(Date(b.time)), t.footnote1, c.onSurfaceVariant)
                            if (b.remark.isNotEmpty()) ThemeText(b.remark, t.footnote1, c.onSurfaceVariant)
                        }
                        ThemeText(String.format(Locale.getDefault(), "-%.2f", b.money), t.body1, c.error)
                        ThemeCheckbox(checked = b.remoteId in state.selected, onCheckedChange = { state.toggle(b.remoteId) })
                    }
                }
            }
        }
        ThemePrimaryButton({ onConfirm(state.selected) }, stringResource(R.string.btn_confirm), Modifier.fillMaxWidth().testTag(BillSelectorTags.OK))
    }
}
