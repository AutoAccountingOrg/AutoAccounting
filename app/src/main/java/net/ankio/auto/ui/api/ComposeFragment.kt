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

package net.ankio.auto.ui.api

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import net.ankio.theme.AutoTheme
import net.ankio.theme.compat.ThemeSurface

/**
 * 迁移期的 Compose 页面宿主。
 *
 * 导航仍由 nav_graph（Fragment）驱动，页面内容完全由 [Content] 提供；
 * 待全部页面迁移完成后，可整体切换到 Navigation Compose 并删除这些宿主。
 */
abstract class ComposeFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?,
    ): View = ComposeView(requireContext()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        setContent {
            AutoTheme {
                ThemeSurface { Content() }
            }
        }
    }

    /** 页面内容，已被 AutoTheme + ThemeSurface 包裹 */
    @Composable
    protected abstract fun Content()

    /** 返回上一页 */
    protected fun navigateUp() {
        findNavController().popBackStack()
    }
}
