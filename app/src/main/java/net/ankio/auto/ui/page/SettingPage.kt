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

package net.ankio.auto.ui.page

import androidx.compose.runtime.Composable
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import net.ankio.auto.R
import net.ankio.auto.http.LicenseNetwork
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.ui.screen.setting.ActivationRepository
import net.ankio.auto.ui.screen.setting.SettingEntry
import net.ankio.auto.ui.screen.setting.SettingMessage
import net.ankio.auto.ui.screen.setting.SettingScreen
import net.ankio.auto.ui.screen.setting.SettingViewModel
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.CustomTabsHelper

/** 设置首页 —— nav_graph 宿主 */
class SettingPage : ComposePage() {
    private var vm: SettingViewModel? = null

    override fun onResume() {
        super.onResume()
        vm?.loadInfo()
    }

    @Composable
    override fun Content() {
        val viewModel = viewModel<SettingViewModel>(factory = viewModelFactory {
            initializer {
                SettingViewModel(ActivationRepository.Default) { m ->
                    when (m) {
                        is SettingMessage.Info -> ToastUtils.info(m.res)
                        is SettingMessage.Error -> ToastUtils.error(getString(m.res, *m.args.toTypedArray()))
                    }
                }
            }
        }).also { vm = it }
        SettingScreen(
            viewModel,
            onPurchase = { CustomTabsHelper.launchUrl(requireActivity(), LicenseNetwork.url.toUri()) },
            onOpen = { e ->
                appNav().navigate(
                    when (e) {
                        SettingEntry.Recognition -> R.id.recognitionPage
                        SettingEntry.Recording -> R.id.recordingPreferencePage
                        SettingEntry.Interaction -> R.id.interactionPreferencePage
                        SettingEntry.AiAssistant -> R.id.aiAssistantPreferencePage
                        SettingEntry.DataManagement -> R.id.dataManagementPreferencePage
                        SettingEntry.Appearance -> R.id.uiSettingsPage
                        SettingEntry.System -> R.id.systemPreferencePage
                        SettingEntry.About -> R.id.aboutPreferencePage
                    }
                )
            },
        )
    }
}
