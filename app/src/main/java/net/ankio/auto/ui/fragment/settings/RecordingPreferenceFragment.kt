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

package net.ankio.auto.ui.fragment.settings

import androidx.navigation.fragment.findNavController
import net.ankio.auto.R
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.PrefsFragment
import net.ankio.auto.ui.dialog.AppDialog
import net.ankio.auto.ui.dialog.BookSelectorDialog
import net.ankio.auto.ui.dialog.CurrencySelectorDialog
import net.ankio.auto.ui.screen.prefs.RecordingPrefs
import net.ankio.auto.utils.PrefManager

/** 记账设置；选择器暂沿用旧 View 弹窗 */
class RecordingPreferenceFragment : PrefsFragment() {
    override val titleRes = R.string.setting_title_recording

    private val effects = object : RecordingPrefs.Effects {
        override fun pickBookApp() {
            BaseSheetDialog.create<AppDialog>(requireContext()).setOnClose { controller.invalidate() }.show()
        }
        override fun pickDefaultBook() {
            BaseSheetDialog.create<BookSelectorDialog>(requireContext())
                .setShowSelect(false)
                .setCallback { book, _ -> PrefManager.defaultBook = book.name; controller.invalidate() }
                .show()
        }
        override fun pickBaseCurrency() {
            BaseSheetDialog.create<CurrencySelectorDialog>(requireContext())
                .setSingleSelectMode(true)
                .setBaseCurrency(PrefManager.baseCurrency)
                .setSelectedCodes(setOf(PrefManager.baseCurrency))
                .setCallback { models ->
                    val code = models.firstOrNull()?.code ?: return@setCallback
                    PrefManager.baseCurrency = code
                    controller.invalidate()
                }
                .show()
        }
        override fun pickCurrencies() {
            BaseSheetDialog.create<CurrencySelectorDialog>(requireContext())
                .setBaseCurrency(PrefManager.baseCurrency)
                .setSelectedCodes(PrefManager.getSelectedCurrencySet())
                .setCallback { models ->
                    // 本位币始终在常用列表中
                    val codes = models.map { it.code }.toMutableSet().apply { add(PrefManager.baseCurrency) }
                    PrefManager.selectedCurrencies = codes.joinToString(",")
                    controller.invalidate()
                }
                .show()
        }
        override fun openRemarkFormat() { findNavController().navigate(R.id.remarkFormatFragment) }
    }

    override fun createController() = RecordingPrefs.controller(RecordingPrefs.store(), effects)
}
