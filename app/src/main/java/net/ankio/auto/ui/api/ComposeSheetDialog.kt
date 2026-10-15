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

import android.content.Context
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ViewCompositionStrategy
import net.ankio.auto.databinding.DialogComposeHostBinding
import net.ankio.theme.AutoTheme

/**
 * 内容用 Compose 编写的底部弹窗。沿用 BaseSheetDialog 的外壳（圆角/悬浮窗/生命周期），
 * ComponentDialog 在 setContentView 时会挂好 ViewTree 的 Lifecycle/SavedState 所有者。
 */
abstract class ComposeSheetDialog(context: Context) : BaseSheetDialog<DialogComposeHostBinding>(context) {

    @Composable
    protected abstract fun Content()

    override fun onViewCreated(view: View?) {
        super.onViewCreated(view)
        binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        binding.composeView.setContent { AutoTheme { Content() } }
    }
}
