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

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.core.net.toUri
import net.ankio.auto.R
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.about.AboutController
import net.ankio.auto.ui.screen.about.AboutEffects
import net.ankio.auto.ui.screen.about.AboutScreen
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.CustomTabsHelper
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.utils.SystemUtils

/** 关于应用 —— nav_graph 宿主 */
class AboutPreferenceFragment : ComposeFragment() {

    private val effects = object : AboutEffects {
        override fun openUrl(url: String) = CustomTabsHelper.launchUrlOrCopy(url)
        override fun sendMail(uri: String) {
            val intent = Intent(Intent.ACTION_SENDTO).apply { data = uri.toUri() }
            if (intent.resolveActivity(requireActivity().packageManager) != null) startActivity(intent)
        }
        override fun copy(text: String) {
            SystemUtils.copyToClipboard(text)
            ToastUtils.info(getString(R.string.copy_command_success))
        }
        override fun markHelpRead() { PrefManager.helpDocumentationOpened = true }
    }

    @Composable
    override fun Content() {
        val controller = remember { AboutController(::getString, effects) }
        AboutScreen(controller, onBack = ::navigateUp)
    }
}
