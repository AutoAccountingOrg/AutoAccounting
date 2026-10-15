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
import net.ankio.auto.service.CoreService
import net.ankio.auto.ui.api.PrefsFragment
import net.ankio.auto.ui.screen.prefs.InteractionPrefs

/** 交互设置 */
class InteractionPreferenceFragment : PrefsFragment() {
    override val titleRes = R.string.setting_title_interaction
    override fun createController() = InteractionPrefs.controller(
        InteractionPrefs.store(),
        // 双击背部触发 OCR 由 CoreService 承载，运行中时重启以即时生效
        onBackTapChanged = { if (CoreService.isRunning(requireContext())) CoreService.restart(requireActivity()) },
        openPageSignatures = { findNavController().navigate(R.id.action_interactionPreferenceFragment_to_pageSignaturesFragment) },
    )
}
