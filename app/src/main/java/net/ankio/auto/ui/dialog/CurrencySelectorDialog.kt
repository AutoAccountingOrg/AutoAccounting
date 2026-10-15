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
import kotlinx.coroutines.withTimeoutOrNull
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.currencyselect.CurrencySelector
import net.ankio.auto.ui.screen.currencyselect.CurrencySelectorState
import org.ezbook.server.constant.Currency
import org.ezbook.server.db.model.CurrencyModel
import org.ezbook.server.tools.CurrencyService

/** 币种选择弹窗（Compose 内容）；API 与旧版一致 */
class CurrencySelectorDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var callback: ((List<CurrencyModel>) -> Unit)? = null
    private var selectedCodes: Set<String> = emptySet()
    private var singleSelectMode = false
    private var filterCodes: Set<String>? = null
    private var baseCurrencyCode: String = ""

    fun setSelectedCodes(codes: Set<String>) = apply { this.selectedCodes = codes }
    fun setSingleSelectMode(enabled: Boolean) = apply { this.singleSelectMode = enabled }
    fun setFilterCodes(codes: Set<String>?) = apply { this.filterCodes = codes }
    fun setBaseCurrency(code: String) = apply { this.baseCurrencyCode = code }
    fun setCallback(callback: (List<CurrencyModel>) -> Unit) = apply { this.callback = callback }

    @Composable
    override fun Content() {
        val names = remember { Currency.entries.associate { it.name to it.name(ctx) } }
        val state = remember {
            CurrencySelectorState(singleSelectMode, baseCurrencyCode, selectedCodes, filterCodes, { names[it] }) {
                withTimeoutOrNull(30_000L) { CurrencyService.getModels(baseCurrencyCode) }
            }
        }
        LaunchedEffect(state) { state.refresh() }
        CurrencySelector(state) { callback?.invoke(it); dismiss() }
    }
}
