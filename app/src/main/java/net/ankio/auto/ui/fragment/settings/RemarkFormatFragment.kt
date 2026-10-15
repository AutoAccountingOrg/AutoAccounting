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

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.remark.RemarkFormatScreen
import net.ankio.auto.ui.screen.remark.RemarkFormatViewModel
import net.ankio.auto.ui.utils.ToastUtils

/** 备注格式设置 —— nav_graph 宿主 */
class RemarkFormatFragment : ComposeFragment() {
    @Composable
    override fun Content() {
        RemarkFormatScreen(
            viewModel = viewModel<RemarkFormatViewModel>(),
            onBack = ::navigateUp,
            onSaved = {
                ToastUtils.info(getString(R.string.js_saved))
                navigateUp()
            },
        )
    }
}
