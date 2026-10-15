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
package net.ankio.auto.ui.screen.billmore

import net.ankio.auto.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import net.ankio.auto.ui.screen.common.BillRow
import net.ankio.auto.ui.screen.common.BillRowPrefs
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import org.ezbook.server.db.model.BillInfoModel

const val BILL_MORE_EMPTY = "bm:empty"

/** 合并账单的子账单列表状态 */
class BillMoreState(private val load: suspend () -> List<BillInfoModel>) {
    var loading by mutableStateOf(true); private set
    var bills by mutableStateOf<List<BillInfoModel>>(emptyList()); private set

    suspend fun refresh() {
        loading = true
        bills = runCatching { load() }.getOrDefault(emptyList())
        loading = false
    }

    /** 编辑保存后按 id 替换 */
    fun replace(updated: BillInfoModel) { bills = bills.map { if (it.id == updated.id) updated else it } }
}

@Composable
fun BillMoreList(state: BillMoreState, prefs: BillRowPrefs, onEdit: (BillInfoModel) -> Unit, onUngroup: (BillInfoModel) -> Unit) {
    when {
        state.loading -> ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        // 空态限制高度：EmptyHint 默认 fillMaxSize，在底部弹窗中会撑满整屏
        state.bills.isEmpty() -> EmptyHint(Modifier.testTag(BILL_MORE_EMPTY).fillMaxWidth().heightIn(max = 160.dp),
            title = stringResource(R.string.empty_bill_more_title), compact = true)
        else -> LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(state.bills, key = { it.id }) { b ->
                BillRow(b, onClick = { onEdit(b) }, onLongClick = { onUngroup(b) }, onMore = null, prefs = prefs.copy(showMore = false))
            }
        }
    }
}
