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
import net.ankio.auto.ui.api.PrefsFragment
import net.ankio.auto.ui.screen.prefs.AiAssistantPrefs

/** AI 助理设置 */
class AIAssistantPreferenceFragment : PrefsFragment() {
    override val titleRes = R.string.setting_title_ai_assistant
    override fun createController() =
        AiAssistantPrefs.controller(AiAssistantPrefs.store(), openAiConfig = { findNavController().navigate(R.id.aiConfigFragment) })
}
