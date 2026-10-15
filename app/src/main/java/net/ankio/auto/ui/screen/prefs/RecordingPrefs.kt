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

package net.ankio.auto.ui.screen.prefs

import net.ankio.auto.R
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.constant.Currency

/** 记账设置 */
object RecordingPrefs {

    /** 需要旧 View 弹窗或导航的动作；完成后由宿主调用 controller.invalidate() */
    interface Effects {
        fun pickBookApp()
        fun pickDefaultBook()
        fun pickBaseCurrency()
        fun pickCurrencies()
        fun openRemarkFormat()
    }

    private fun b(get: () -> Boolean, set: (Boolean) -> Unit) = get to set

    fun store(): PrefStore = TablePrefStore(
        bools = mapOf(
            "manualSync" to b({ PrefManager.manualSync }, { PrefManager.manualSync = it }),
            "autoRecordBill" to b({ PrefManager.autoRecordBill }, { PrefManager.autoRecordBill = it }),
            "landscapeDnd" to b({ PrefManager.landscapeDnd }, { PrefManager.landscapeDnd = it }),
            "autoGroup" to b({ PrefManager.autoGroup }, { PrefManager.autoGroup = it }),
            "autoTransferRecognition" to b({ PrefManager.autoTransferRecognition }, { PrefManager.autoTransferRecognition = it }),
            "ruleMatchIncludeDisabled" to b({ PrefManager.ruleMatchIncludeDisabled }, { PrefManager.ruleMatchIncludeDisabled = it }),
            "showRuleName" to b({ PrefManager.showRuleName }, { PrefManager.showRuleName = it }),
            "featureFee" to b({ PrefManager.featureFee }, { PrefManager.featureFee = it }),
            "featureTag" to b({ PrefManager.featureTag }, { PrefManager.featureTag = it }),
            "billFlagNotCount" to b({ PrefManager.billFlagNotCount }, { PrefManager.billFlagNotCount = it }),
            "billFlagNotBudget" to b({ PrefManager.billFlagNotBudget }, { PrefManager.billFlagNotBudget = it }),
            "autoCreateCategory" to b({ PrefManager.rememberCategory }, { PrefManager.rememberCategory = it }),
            "featureAssetManage" to b({ PrefManager.featureAssetManage }, { PrefManager.featureAssetManage = it }),
            "featureMultiCurrency" to b({ PrefManager.featureMultiCurrency }, { PrefManager.featureMultiCurrency = it }),
            "featureReimbursement" to b({ PrefManager.featureReimbursement }, { PrefManager.featureReimbursement = it }),
            "featureDebt" to b({ PrefManager.featureDebt }, { PrefManager.featureDebt = it }),
            "autoAssetMapping" to b({ PrefManager.autoAssetMapping }, { PrefManager.autoAssetMapping = it }),
            "featureMultiBook" to b({ PrefManager.featureMultiBook }, { PrefManager.featureMultiBook = it }),
        ),
        strs = mapOf(
            "bookApp" to ({ PrefManager.bookApp } to { v: String -> PrefManager.bookApp = v }),
            "defaultBook" to ({ PrefManager.defaultBook } to { v: String -> PrefManager.defaultBook = v }),
            "noteFormat" to ({ PrefManager.noteFormat } to { v: String -> PrefManager.noteFormat = v }),
            "baseCurrency" to ({ PrefManager.baseCurrency } to { v: String -> PrefManager.baseCurrency = v }),
            "selectedCurrencies" to ({ PrefManager.getSelectedCurrencySet().joinToString(",") } to { v: String -> PrefManager.selectedCurrencies = v }),
        ),
        ints = mapOf(
            "delayedSyncThreshold" to ({ PrefManager.delayedSyncThreshold } to { v: Int -> PrefManager.delayedSyncThreshold = v }),
            "autoGroupTimeThreshold" to ({ PrefManager.autoGroupTimeThreshold } to { v: Int -> PrefManager.autoGroupTimeThreshold = v }),
            "autoTransferTimeThreshold" to ({ PrefManager.autoTransferTimeThreshold } to { v: Int -> PrefManager.autoTransferTimeThreshold = v }),
        ),
    )

    fun controller(store: PrefStore, fx: Effects): PrefsController {
        fun on(key: String) = store.bool(key)
        fun sw(key: String, icon: Int, title: Int, summary: Int?, enabled: () -> Boolean = { true }, after: (Boolean) -> Unit = {}) =
            SwitchPref(key, icon, title, summary, { store.bool(key) }, { store.setBool(key, it); after(it) }, enabled)
        /** 整数输入项；[min] 为允许的最小值 */
        fun number(key: String, icon: Int, title: Int, min: Int, enabled: () -> Boolean, summary: (android.content.Context, Int) -> String) =
            TextPref(key, icon, title, { summary(it, store.int(key)) }, { store.int(key).toString() },
                { t -> t.trim().toIntOrNull()?.takeIf { it >= min }?.let { store.setInt(key, it); true } ?: false },
                numeric = true, enabled = enabled)
        val assetOn = { on("featureAssetManage") }
        val currencyOn = { assetOn() && on("featureMultiCurrency") }

        return PrefsController(listOf(
            PrefSection(R.string.setting_category_book_app, listOf(
                ClickPref("bookApp", R.drawable.ic_apps, R.string.setting_book_app,
                    { store.str("bookApp").ifEmpty { it.getString(R.string.setting_book_app_summary) } }, fx::pickBookApp),
                // 开启手动同步时，延迟阈值重置为 0（实时）
                sw("manualSync", R.drawable.ic_sync, R.string.setting_manual_sync, R.string.setting_manual_sync_summary) {
                    if (it && store.int("delayedSyncThreshold") != 0) store.setInt("delayedSyncThreshold", 0)
                },
                number("delayedSyncThreshold", R.drawable.ic_sync, R.string.setting_delayed_sync_threshold, 0, { !on("manualSync") }) { ctx, v ->
                    if (v == 0) ctx.getString(R.string.setting_delayed_sync_threshold_realtime)
                    else ctx.getString(R.string.setting_delayed_sync_threshold_summary, v)
                },
            )),
            PrefSection(R.string.setting_category_recording_mode, listOf(
                sw("autoRecordBill", R.drawable.setting_icon_auto, R.string.setting_auto_record_bill, R.string.setting_auto_record_bill_summary),
                sw("landscapeDnd", R.drawable.setting_landscape_dnd, R.string.setting_landscape_dnd, R.string.setting_landscape_dnd_summary),
            )),
            PrefSection(R.string.setting_category_bill_recognition, listOf(
                sw("autoGroup", R.drawable.setting_icon_repeat, R.string.setting_auto_group, R.string.setting_auto_group_summary),
                number("autoGroupTimeThreshold", R.drawable.setting_icon_repeat, R.string.setting_auto_group_time_threshold, 1, { on("autoGroup") }) { ctx, v ->
                    ctx.resources.getQuantityString(R.plurals.setting_auto_group_time_threshold_summary, v, v)
                },
                sw("autoTransferRecognition", R.drawable.ic_swap_horiz, R.string.setting_auto_transfer_recognition, R.string.setting_auto_transfer_recognition_summary),
                number("autoTransferTimeThreshold", R.drawable.ic_swap_horiz, R.string.setting_auto_transfer_time_threshold, 1, { on("autoTransferRecognition") }) { ctx, v ->
                    ctx.resources.getQuantityString(R.plurals.setting_auto_transfer_time_threshold_summary, v, v)
                },
                sw("ruleMatchIncludeDisabled", R.drawable.ic_ai, R.string.setting_rule_match_include_disabled, R.string.setting_rule_match_include_disabled_summary),
            )),
            PrefSection(R.string.setting_category_bill_management, listOf(
                sw("showRuleName", R.drawable.setting2_icon_rule, R.string.setting_bill_show_rule, R.string.setting_bill_show_rule_summary),
                sw("featureFee", R.drawable.setting_icon_fee, R.string.setting_fee, R.string.setting_fee_summary),
                sw("featureTag", R.drawable.ic_label, R.string.setting_tag, R.string.setting_tag_summary),
                ClickPref("remarkFormat", R.drawable.icon_edit, R.string.setting_bill_remark,
                    { store.str("noteFormat") }, fx::openRemarkFormat),
            )),
            PrefSection(R.string.setting_category_bill_mark, listOf(
                sw("billFlagNotCount", R.drawable.ic_bill_flag_not_count, R.string.bill_flag_not_count, null),
                sw("billFlagNotBudget", R.drawable.ic_bill_flag_not_budget, R.string.bill_flag_not_budget, null),
            )),
            PrefSection(R.string.setting_category_category_management, listOf(
                sw("autoCreateCategory", R.drawable.ic_category, R.string.setting_auto_create_category, R.string.setting_auto_create_category_summary),
            )),
            PrefSection(R.string.setting_category_asset_management, listOf(
                // 关闭资产管理时一并关闭自动资产映射
                sw("featureAssetManage", R.drawable.ic_account_balance_wallet, R.string.setting_asset_manager, R.string.setting_asset_manager_summary) {
                    if (!it) store.setBool("autoAssetMapping", false)
                },
                sw("featureMultiCurrency", R.drawable.float_money, R.string.setting_currency_manager, R.string.setting_currency_manager_summary, assetOn),
                ClickPref("baseCurrency", R.drawable.float_money, R.string.setting_base_currency, { ctx ->
                    val c = runCatching { Currency.valueOf(store.str("baseCurrency")) }.getOrDefault(Currency.CNY)
                    ctx.getString(R.string.setting_base_currency_summary, c.name(ctx))
                }, fx::pickBaseCurrency, currencyOn),
                ClickPref("selectedCurrencies", R.drawable.float_money, R.string.setting_selected_currencies, { ctx ->
                    val n = store.str("selectedCurrencies").split(",").count { it.isNotBlank() }
                    ctx.resources.getQuantityString(R.plurals.setting_selected_currencies_summary, n, n)
                }, fx::pickCurrencies, currencyOn),
                sw("featureReimbursement", R.drawable.setting_icon_reimbursement, R.string.setting_reimbursement, R.string.setting_reimbursement_summary, assetOn),
                sw("featureDebt", R.drawable.setting_icon_debt, R.string.setting_debt, R.string.setting_debt_summary, assetOn),
                SwitchPref("autoAssetMapping", R.drawable.setting_icon_ai_map, R.string.setting_auto_asset_mapping, null,
                    { store.bool("autoAssetMapping") }, { store.setBool("autoAssetMapping", it) }, assetOn,
                    dynamicSummary = { ctx ->
                        ctx.getString(if (assetOn()) R.string.setting_auto_asset_mapping_summary else R.string.setting_auto_asset_mapping_disabled)
                    }),
            )),
            PrefSection(R.string.setting_category_book_config, listOf(
                sw("featureMultiBook", R.drawable.ic_book, R.string.setting_book_manager, R.string.setting_book_manager_summary),
                ClickPref("defaultBook", R.drawable.ic_book, R.string.setting_default_book,
                    { store.str("defaultBook").ifEmpty { it.getString(R.string.setting_default_book_summary) } },
                    fx::pickDefaultBook, { on("featureMultiBook") }),
            )),
        ))
    }
}
