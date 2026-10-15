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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.BuildConfig
import net.ankio.auto.http.api.BillAPI
import net.ankio.auto.utils.BillTool
import net.ankio.auto.utils.PrefManager
import java.util.Calendar

class MonthlyCardViewModel : ViewModel() {
    var incomeAmount by mutableStateOf("0.00")
        private set
    var expenseAmount by mutableStateOf("0.00")
        private set
    /** 结余 = 收入 - 支出 */
    var balanceAmount by mutableStateOf("0.00")
        private set

    var isExpenseRed by mutableStateOf(PrefManager.isExpenseRed)
        private set
    var isIncomeUp by mutableStateOf(PrefManager.isIncomeUp)
        private set

    var showAiButton by mutableStateOf(PrefManager.aiMonthlySummary)
        private set
    var showSyncButton by mutableStateOf(PrefManager.bookApp != BuildConfig.APPLICATION_ID)
        private set

    private var incomeRaw: Double = 0.0
    private var expenseRaw: Double = 0.0

    fun togglePrivacy() {
        PrefManager.homePrivacyMode = !PrefManager.homePrivacyMode
        applyAmountText()
    }

    fun refresh() {
        isExpenseRed = PrefManager.isExpenseRed
        isIncomeUp = PrefManager.isIncomeUp
        showAiButton = PrefManager.aiMonthlySummary
        showSyncButton = PrefManager.bookApp != BuildConfig.APPLICATION_ID

        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH) + 1
            val stats = BillAPI.getMonthlyStats(year, month) ?: return@launch
            incomeRaw = stats["income"] ?: 0.0
            expenseRaw = stats["expense"] ?: 0.0
            applyAmountText()
        }
    }

    private fun applyAmountText() {
        if (PrefManager.homePrivacyMode) {
            incomeAmount = "****"
            expenseAmount = "****"
            balanceAmount = "****"
            return
        }
        incomeAmount = BillTool.formatAmount(incomeRaw)
        expenseAmount = BillTool.formatAmount(expenseRaw)
        balanceAmount = BillTool.formatAmount(incomeRaw - expenseRaw)
    }
}

