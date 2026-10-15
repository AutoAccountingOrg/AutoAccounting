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

/** 交互设置 */
object InteractionPrefs {

    private fun b(get: () -> Boolean, set: (Boolean) -> Unit) = get to set
    private fun s(get: () -> String, set: (String) -> Unit) = get to set

    fun store(): PrefStore = TablePrefStore(
        bools = mapOf(
            "showSuccessPopup" to b({ PrefManager.showSuccessPopup }, { PrefManager.showSuccessPopup = it }),
            "loadSuccess" to b({ PrefManager.loadSuccess }, { PrefManager.loadSuccess = it }),
            "showDuplicatedPopup" to b({ PrefManager.showDuplicatedPopup }, { PrefManager.showDuplicatedPopup = it }),
            "ocrBackTapTrigger" to b({ PrefManager.ocrBackTapTrigger }, { PrefManager.ocrBackTapTrigger = it }),
            "ocrAccessibilityAutoTrigger" to b({ PrefManager.ocrAccessibilityAutoTrigger }, { PrefManager.ocrAccessibilityAutoTrigger = it }),
            "ocrShowAnimation" to b({ PrefManager.ocrShowAnimation }, { PrefManager.ocrShowAnimation = it }),
            "ocrAccessibilityKeepAlive" to b({ PrefManager.ocrAccessibilityKeepAlive }, { PrefManager.ocrAccessibilityKeepAlive = it }),
            "roundStyle" to b({ PrefManager.uiRoundStyle }, { PrefManager.uiRoundStyle = it }),
            "isExpenseRed" to b({ PrefManager.isExpenseRed }, { PrefManager.isExpenseRed = it }),
            "isIncomeUp" to b({ PrefManager.isIncomeUp }, { PrefManager.isIncomeUp = it }),
            "confirmDeleteBill" to b({ PrefManager.confirmDeleteBill }, { PrefManager.confirmDeleteBill = it }),
        ),
        strs = mapOf(
            "floatTimeoutAction" to s({ PrefManager.floatTimeoutAction }, { PrefManager.floatTimeoutAction = it }),
            "floatClick" to s({ PrefManager.floatClick }, { PrefManager.floatClick = it }),
            "floatLongClick" to s({ PrefManager.floatLongClick }, { PrefManager.floatLongClick = it }),
            "floatGravityPosition" to s({ PrefManager.floatGravityPosition }, { PrefManager.floatGravityPosition = it }),
            "toastPosition" to s({ PrefManager.toastPosition }, { PrefManager.toastPosition = it }),
        ),
        ints = mapOf(
            "floatTimeoutOff" to ({ PrefManager.floatTimeoutOff } to { v: Int -> PrefManager.floatTimeoutOff = v }),
        ),
    )

    /** 超时输入：非负整数才接受 */
    fun parseTimeout(text: String): Int? = text.trim().toIntOrNull()?.takeIf { it >= 0 }

    fun controller(store: PrefStore, onBackTapChanged: () -> Unit, openPageSignatures: () -> Unit): PrefsController {
        fun sw(key: String, icon: Int, title: Int, summary: Int, after: () -> Unit = {}) =
            SwitchPref(key, icon, title, summary, { store.bool(key) }, { store.setBool(key, it); after() })
        fun choice(key: String, icon: Int, title: Int, entries: Int, values: Int) =
            ChoicePref(key, icon, title, entries, values, { store.str(key) }, { store.setStr(key, it) })
        return PrefsController(listOf(
            PrefSection(R.string.setting_category_notification_settings, listOf(
                choice("toastPosition", R.drawable.ic_notifications, R.string.setting_toast_position, R.array.toast_position_texts, R.array.toast_position_values),
                sw("showSuccessPopup", R.drawable.ic_notifications, R.string.setting_bill_auto_record, R.string.setting_bill_auto_record_summary),
                sw("loadSuccess", R.drawable.ic_notifications, R.string.setting_load_success, R.string.setting_load_success_summary),
                sw("showDuplicatedPopup", R.drawable.ic_notifications, R.string.setting_duplicated, R.string.setting_duplicated_summary),
            )),
            PrefSection(R.string.setting_category_ocr, listOf(
                sw("ocrAccessibilityKeepAlive", R.drawable.ic_ocr, R.string.setting_ocr_accessibility_keep_alive, R.string.setting_ocr_accessibility_keep_alive_summary),
                sw("ocrBackTapTrigger", R.drawable.ic_ocr, R.string.setting_ocr_back_tap_trigger, R.string.setting_ocr_back_tap_trigger_summary, onBackTapChanged),
                sw("ocrAccessibilityAutoTrigger", R.drawable.ic_ocr, R.string.setting_ocr_accessibility_auto_trigger, R.string.setting_ocr_accessibility_auto_trigger_summary),
                sw("ocrShowAnimation", R.drawable.ic_ocr, R.string.setting_ocr_show_animation, R.string.setting_ocr_show_animation_summary),
                ClickPref("pageSignatures", R.drawable.ic_ocr, R.string.setting_page_signatures,
                    { it.getString(R.string.setting_page_signatures_summary) }, openPageSignatures),
            )),
            PrefSection(R.string.setting_category_popup_style_settings, listOf(
                sw("roundStyle", R.drawable.setting2_icon_round_theme, R.string.setting_round_style, R.string.setting_round_style_summary),
                sw("isExpenseRed", R.drawable.ic_palette, R.string.settings_expense_red_color, R.string.settings_expense_red_color_summary),
                sw("isIncomeUp", R.drawable.ic_trending_up, R.string.settings_income_up_arrow, R.string.settings_income_up_arrow_summary),
            )),
            PrefSection(R.string.setting_category_float_badge, listOf(
                choice("floatGravityPosition", R.drawable.setting_icon_click, R.string.setting_float_badge_position, R.array.float_position_texts, R.array.float_position_values),
                TextPref("floatTimeoutOff", R.drawable.setting_icon_timeout, R.string.setting_float_badge_timeout,
                    summary = { ctx ->
                        val v = store.int("floatTimeoutOff")
                        if (v > 0) ctx.resources.getQuantityString(R.plurals.setting_timeout_seconds, v, v)
                        else ctx.getString(R.string.setting_float_badge_disabled)
                    },
                    get = { store.int("floatTimeoutOff").toString() },
                    set = { t -> parseTimeout(t)?.let { store.setInt("floatTimeoutOff", it); true } ?: false },
                    numeric = true),
                choice("floatTimeoutAction", R.drawable.setting_icon_timeout, R.string.setting_float_timeout_action, R.array.float_click_texts, R.array.float_click_values),
                choice("floatClick", R.drawable.setting_icon_click, R.string.setting_float_click, R.array.float_click_texts, R.array.float_click_values),
                choice("floatLongClick", R.drawable.setting_icon_long_click, R.string.setting_float_long_click, R.array.float_click_texts, R.array.float_click_values),
            )),
            PrefSection(R.string.setting_category_recording_panel, listOf(
                sw("confirmDeleteBill", R.drawable.icon_delete, R.string.setting_confirm_delete_bill, R.string.setting_confirm_delete_bill_summary),
            )),
        ))
    }
}
