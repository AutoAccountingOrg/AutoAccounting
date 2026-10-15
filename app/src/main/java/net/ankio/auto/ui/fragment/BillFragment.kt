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

package net.ankio.auto.ui.fragment

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import net.ankio.auto.R
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.dialog.BillEditorDialog
import net.ankio.auto.ui.dialog.BillMoreDialog
import net.ankio.auto.ui.dialog.DateTimePickerDialog
import net.ankio.auto.ui.screen.bill.BillRepository
import net.ankio.auto.ui.screen.bill.BillScreen
import net.ankio.auto.ui.screen.bill.BillViewModel
import net.ankio.auto.utils.BillTool
import net.ankio.auto.utils.PrefManager

/** 账单列表（底部 Tab）—— nav_graph 宿主；编辑/合并账单/月份选择仍用旧弹窗 */
class BillFragment : ComposeFragment() {
    private var vm: BillViewModel? = null

    override fun onResume() {
        super.onResume()
        vm?.reload()
    }

    @Composable
    override fun Content() {
        val viewModel = viewModel<BillViewModel>(factory = viewModelFactory {
            initializer { BillViewModel(BillRepository.Default, confirmDelete = { PrefManager.confirmDeleteBill }) }
        }).also { if (vm == null) { vm = it; it.reload() } }
        BillScreen(
            viewModel, onBack = null,
            onEdit = { bill ->
                BaseSheetDialog.create<BillEditorDialog>(requireContext()).setBillInfo(bill)
                    .setOnConfirm(viewModel::updated).show()
            },
            onMore = { bill ->
                BaseSheetDialog.create<BillMoreDialog>(requireContext()).setBillInfo(bill)
                    .setOnReload { it.dismiss(); viewModel.reload() }.show()
            },
            onPickMonth = {
                BaseSheetDialog.create<DateTimePickerDialog>(requireContext())
                    .setTitle(getString(R.string.select_month))
                    .setYearMonthOnly(true)
                    .setOnDateTimeSelected { y, m, _, _, _ -> viewModel.selectMonth(y, m) }
                    .show()
            },
            onSync = { BillTool.syncBills() },
        )
    }
}
