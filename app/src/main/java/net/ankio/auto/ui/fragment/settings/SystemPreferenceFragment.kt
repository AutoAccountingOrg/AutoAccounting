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

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.autoApp
import net.ankio.auto.http.api.DatabaseAPI
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.api.PrefsFragment
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.prefs.SystemPrefs
import net.ankio.auto.ui.utils.LoadingUtils
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.SystemUtils
import rikka.material.app.LocaleDelegate

/** 系统设置 */
class SystemPreferenceFragment : PrefsFragment() {
    override val titleRes = R.string.setting_title_system

    private var confirmClear by mutableStateOf(false)

    private val effects = object : SystemPrefs.Effects {
        override fun applyLocale(tag: String) {
            val locale = autoApp.getLocale(tag)
            val config = resources.configuration
            config.setLocale(locale)
            LocaleDelegate.defaultLocale = locale
            requireContext().createConfigurationContext(config)
            requireActivity().recreate()
        }
        override fun applyNightMode(mode: Int) = AppCompatDelegate.setDefaultNightMode(mode)
        override fun recreate() { activity?.recreate() }
        override fun clearDatabase() { confirmClear = true }
    }

    override fun createController() = SystemPrefs.controller(SystemPrefs.store(), effects)

    @Composable
    override fun Content() {
        super.Content()
        if (confirmClear) {
            ConfirmSheet(
                stringResource(R.string.setting_clear_database), stringResource(R.string.clear_db_msg),
                onConfirm = { confirmClear = false; performClear() }, onDismiss = { confirmClear = false },
                confirmText = stringResource(R.string.btn_confirm), cancelText = stringResource(R.string.btn_cancel),
            )
        }
    }

    private fun performClear() {
        viewLifecycleOwner.lifecycleScope.launch {
            val loading = LoadingUtils(requireContext())
            loading.show(R.string.clearing)
            try {
                DatabaseAPI.clear()
                ToastUtils.info(R.string.clear_success)
                SystemUtils.restart()
            } catch (e: Exception) {
                Logger.e("清除数据库失败", e)
                ToastUtils.error(getString(R.string.clear_database_failed, e.message))
            } finally {
                loading.close()
            }
        }
    }
}
