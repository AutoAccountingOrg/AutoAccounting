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

package net.ankio.auto.ui.fragment

import android.os.Bundle
import android.view.View
import androidx.compose.runtime.Composable
import androidx.core.os.bundleOf
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import net.ankio.auto.R
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.screen.aisummary.AiSummaryMessage
import net.ankio.auto.ui.screen.aisummary.AiSummaryScreen
import net.ankio.auto.ui.screen.aisummary.AiSummaryViewModel
import net.ankio.auto.ui.screen.aisummary.AnalysisTaskRepository
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.utils.PrefManager

/** AI 月度总结任务列表 —— nav_graph 宿主 */
class AiSummaryFragment : ComposeFragment() {

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        // 功能关闭时直接返回
        if (!PrefManager.aiMonthlySummary) findNavController().popBackStack()
    }

    @Composable
    override fun Content() {
        val vm = viewModel<AiSummaryViewModel>(factory = viewModelFactory {
            initializer {
                AiSummaryViewModel(AnalysisTaskRepository.Default, { m ->
                    when (m) {
                        is AiSummaryMessage.Info -> ToastUtils.info(m.res)
                        is AiSummaryMessage.Error -> ToastUtils.error(m.res)
                    }
                })
            }
        })
        AiSummaryScreen(vm, onBack = ::navigateUp, onOpen = { id ->
            findNavController().navigate(R.id.analysisDetailFragment, bundleOf("task_id" to id))
        })
    }
}
