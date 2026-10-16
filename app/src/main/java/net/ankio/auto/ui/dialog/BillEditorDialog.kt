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
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import net.ankio.auto.App
import net.ankio.auto.R
import net.ankio.auto.http.api.AssetsAPI
import net.ankio.auto.http.api.AssetsMapAPI
import net.ankio.auto.http.api.BookNameAPI
import net.ankio.auto.http.api.CategoryRuleAPI
import net.ankio.auto.http.api.RuleManageAPI
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.billeditor.AccountLayout
import net.ankio.auto.ui.screen.billeditor.BillEditor
import net.ankio.auto.ui.screen.billeditor.BillEditorFeatures
import net.ankio.auto.ui.screen.billeditor.BillEditorHost
import net.ankio.auto.ui.screen.billeditor.BillEditorLogic
import net.ankio.auto.ui.screen.billeditor.BillEditorState
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.BillTool
import net.ankio.auto.utils.DateUtils
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.constant.AssetsType
import org.ezbook.server.constant.BillAction
import org.ezbook.server.constant.BillType
import org.ezbook.server.constant.Currency
import org.ezbook.server.db.model.BillInfoModel

/** 账单编辑弹窗（Compose 内容）；API 与旧版一致，悬浮窗与页面共用 */
class BillEditorDialog internal constructor(context: Context) : ComposeSheetDialog(context), BillEditorHost {
    private var billInfoModel: BillInfoModel? = null
    private var onCancelClick: ((BillInfoModel) -> Unit)? = null
    private var onConfirmClick: ((BillInfoModel) -> Unit)? = null
    private var state: BillEditorState? = null

    fun setBillInfo(billInfo: BillInfoModel) = apply {
        billInfoModel = billInfo
        state?.let { if (it.bill === billInfo) it.reload() }
    }
    fun setOnCancel(callback: (BillInfoModel) -> Unit) = apply { onCancelClick = callback }
    fun setOnConfirm(callback: (BillInfoModel) -> Unit) = apply { onConfirmClick = callback }

    private fun features() = BillEditorFeatures(
        assetManage = PrefManager.featureAssetManage, debt = PrefManager.featureDebt, reimbursement = PrefManager.featureReimbursement,
        fee = PrefManager.featureFee, multiCurrency = PrefManager.featureMultiCurrency, tag = PrefManager.featureTag,
        flagNotCount = PrefManager.billFlagNotCount, flagNotBudget = PrefManager.billFlagNotBudget, showRuleName = PrefManager.showRuleName,
    )

    @Composable
    override fun Content() {
        val bill = billInfoModel ?: return
        val s = remember(bill) {
            BillEditorState(bill, features(), PrefManager.rememberCategory, PrefManager.autoAssetMapping).also { state = it }
        }
        LaunchedEffect(Unit) { refreshEvent.collect { s.reload() } }
        val suggestions by produceState(emptyList<String>(), s.bill.type) {
            val wanted = when (s.bill.type) {
                BillType.ExpendLending, BillType.IncomeRepayment -> AssetsType.BORROWER
                BillType.ExpendRepayment, BillType.IncomeLending -> AssetsType.CREDITOR
                else -> null
            }
            value = if (wanted == null) emptyList() else runCatching { AssetsAPI.list().filter { it.type == wanted }.map { it.name } }.getOrDefault(emptyList())
        }
        val currencyName = runCatching { Currency.valueOf(s.bill.currencyCode()).name(ctx) }.getOrDefault(s.bill.currencyCode())
        BillEditor(s, this, suggestions, currencyName, BillTool.getConversionText(s.bill.also { s.version })) {
            val icon by produceState<String?>(null, s.bill.bookName) { value = runCatching { BookNameAPI.getBook(s.bill.bookName).icon }.getOrNull() }
            UrlIcon(icon, R.drawable.default_book, Modifier.size(28.dp))
        }
    }

    private fun edit(block: BillInfoModel.() -> Unit) { state?.edit(block) }

    override fun pickBook() {
        BaseSheetDialog.create<BookSelectorDialog>(ctx).setCurrent(billInfoModel?.bookName.orEmpty()).setCallback { book, _ -> edit { bookName = book.name } }.show()
    }

    override fun pickCategory() {
        val bill = billInfoModel ?: return
        BaseSheetDialog.create<CategorySelectorDialog>(ctx).setBookName(bill.bookName).setType(BillTool.getType(bill.type))
            .setOnTypeChanged { t -> state?.setMainType(t) }
            .setCallback { parent, child -> edit { cateName = BillTool.getCateName(parent?.name ?: "", child?.name) } }.show()
    }

    override fun pickTime() {
        val bill = billInfoModel ?: return
        BaseSheetDialog.create<DateTimePickerDialog>(ctx).setDateTimeFromMillis(bill.time)
            .setOnDateTimeSelected { y, mo, d, h, mi -> edit { time = DateUtils.getTime(y, mo, d, h, mi, 0) } }.show()
    }

    override fun pickTags() {
        val bill = billInfoModel ?: return
        BaseSheetDialog.create<TagSelectorDialog>(ctx).setSelectedTags(bill.getTagList()).setCallback { edit { setTagList(it) } }.show()
    }

    override fun pickCurrency() {
        val bill = billInfoModel ?: return
        BaseSheetDialog.create<CurrencySelectorDialog>(ctx).setSingleSelectMode(true).setBaseCurrency(PrefManager.baseCurrency)
            .setFilterCodes(PrefManager.getSelectedCurrencySet()).setSelectedCodes(setOf(bill.currencyCode()))
            .setCallback { models -> models.firstOrNull()?.let { m -> edit { currency = m.toJson() } } }.show()
    }

    override fun pickAsset(first: Boolean) {
        BaseSheetDialog.create<AssetsSelectorDialog>(ctx).setFilter(listOf(AssetsType.NORMAL, AssetsType.CREDIT))
            .setCurrent(billInfoModel?.let { if (first) it.accountNameFrom else it.accountNameTo }.orEmpty())
            .setCallback { a -> state?.setAccount(first, a.name) }.show()
    }

    override fun pickBills() {
        val bill = billInfoModel ?: return
        val selected = BillEditorLogic.chosenBills(bill).toMutableList()
        val action = if (bill.type == BillType.IncomeReimbursement) BillAction.SYNC_REIMBURSE_BILL else BillAction.SYNC_RECENT_EXPENSE_BILL
        BaseSheetDialog.create<BillSelectorDialog>(ctx).setSelectedBills(selected).setBillType(action, bill.bookName)
            .setCallback { edit { extendData = selected.joinToString(", ") } }.show()
    }

    override fun disableRule() {
        val bill = billInfoModel ?: return
        BaseSheetDialog.create<BottomSheetDialogBuilder>(ctx).setTitleInt(R.string.disable_rule_title)
            .setMessage(ctx.getString(R.string.disable_rule_message, bill.ruleName))
            .setPositiveButton(R.string.sure_msg) { _, _ ->
                launch {
                    runCatching {
                        val rule = RuleManageAPI.list("", "", "", 1, 1, BillEditorLogic.ruleSearchKey(bill.ruleName)).firstOrNull()
                        if (rule == null) { ToastUtils.error(R.string.rule_not_found); return@launch }
                        rule.enabled = false
                        RuleManageAPI.put(rule)
                        ToastUtils.info(R.string.rule_disabled_successfully)
                        state?.ruleDisabled = true
                    }.onFailure { ToastUtils.error(R.string.rule_disable_failed) }
                }
            }.setNegativeButton(R.string.cancel_msg, null).show()
    }

    override fun cancel() {
        val bill = billInfoModel ?: return
        dismiss()
        onCancelClick?.invoke(bill)
    }

    override fun confirm() {
        val s = state ?: return
        val bill = s.bill
        PrefManager.rememberCategory = s.rememberCategory
        PrefManager.autoAssetMapping = s.rememberAsset
        if (s.shouldRememberCategory()) BillEditorLogic.autoCategoryRule(bill)?.let { rule ->
            App.launchIO { runCatching { CategoryRuleAPI.put(rule); ToastUtils.info(ctx.getString(R.string.remember_category_success, bill.cateName)) } }
        }
        if (s.rememberAsset) {
            val pairs = BillEditorLogic.assetMapPairs(bill)
            if (pairs.isNotEmpty()) App.launchIO {
                pairs.forEach { (raw, new) ->
                    val m = AssetsMapAPI.getByName(raw) ?: return@forEach
                    if (m.mapName != new) { m.mapName = new; runCatching { AssetsMapAPI.put(m) } }
                }
            }
        }
        BillTool.saveBill(bill)
        onConfirmClick?.invoke(bill)
        dismiss()
    }

    companion object {
        val refreshEvent = MutableSharedFlow<Boolean>(replay = 1)
        fun notifyRefresh() { refreshEvent.tryEmit(true) }
    }
}
