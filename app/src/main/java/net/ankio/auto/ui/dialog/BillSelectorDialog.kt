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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.http.api.BookBillAPI
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.billselect.BillSelector
import net.ankio.auto.ui.screen.billselect.BillSelectorState
import org.ezbook.server.constant.BillAction
import org.ezbook.server.constant.Setting
import org.ezbook.server.db.model.BookBillModel

/**
 * 账单选择弹窗（Compose 内容）；API 与旧版一致：
 * 确认时把选择结果写回 [setSelectedBills] 传入的列表，然后回调。
 */
class BillSelectorDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var selectedBills: MutableList<String> = mutableListOf()
    private var billType: BillAction = BillAction.SYNC_REIMBURSE_BILL
    private var callback: (() -> Unit)? = null
    var bookName: String = ""

    fun setSelectedBills(bills: MutableList<String>) = apply { selectedBills = bills }
    fun setBillType(type: BillAction, bookName: String) = apply { billType = type; this.bookName = bookName }
    fun setCallback(callback: () -> Unit) = apply { this.callback = callback }

    /** 请求目标应用同步待选账单，轮询直到有数据或 30s 超时 */
    private suspend fun fetch(): List<BookBillModel> = withContext(Dispatchers.IO) {
        val hash = selectorHashKey(billType)
        // 按真实的同步类型清空旧数据并重置哈希，迫使目标应用重新上传（否则会读到上次的旧数据）
        BookBillAPI.put(arrayListOf(), "", hash)
        withContext(Dispatchers.Main) { AppAdapterManager.adapter().syncWaitBills(billType, bookName) }
        delay(2_000)
        withTimeoutOrNull(30_000L) {
            var list: List<BookBillModel>
            while (true) {
                list = runCatching { BookBillAPI.list(hash) }.onFailure { Logger.e("Failed to load bills", it) }.getOrElse { emptyList() }
                if (list.isNotEmpty()) break
                delay(500)
            }
            list
        } ?: emptyList()
    }

    @Composable
    override fun Content() {
        val state = remember { BillSelectorState(billType == BillAction.SYNC_REIMBURSE_BILL, selectedBills) { fetch() } }
        LaunchedEffect(state) { state.refresh() }
        BillSelector(state) {
            selectedBills.clear(); selectedBills.addAll(it)
            callback?.invoke(); dismiss()
        }
    }
}

/** 待选账单的同步类型（与 Hook 端上传使用的类型一致） */
internal fun selectorHashKey(type: BillAction): String =
    if (type == BillAction.SYNC_RECENT_EXPENSE_BILL) Setting.HASH_BILL else Setting.HASH_BAOXIAO_BILL
