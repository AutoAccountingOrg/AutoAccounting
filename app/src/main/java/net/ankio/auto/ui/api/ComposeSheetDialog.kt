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
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import androidx.compose.ui.platform.ViewCompositionStrategy
import net.ankio.auto.databinding.DialogComposeHostBinding
import net.ankio.theme.AutoTheme

/**
 * 内容用 Compose 编写的底部弹窗。沿用 BaseSheetDialog 的外壳（圆角/悬浮窗/生命周期），
 * ComponentDialog 在 setContentView 时会挂好 ViewTree 的 Lifecycle/SavedState 所有者。
 */
abstract class ComposeSheetDialog(context: Context) : BaseSheetDialog<DialogComposeHostBinding>(context) {

    private val composeViewModelStore = object : androidx.lifecycle.ViewModelStoreOwner {
        override val viewModelStore = androidx.lifecycle.ViewModelStore()
    }

    @Composable
    protected abstract fun Content()

    override fun onViewCreated(view: View?) {
        super.onViewCreated(view)
        // 悬浮窗模式下宿主是 Service，ComposeView 找不到 ViewTree owner；显式挂到 Dialog 自身
        // Compose 从 ComposeView 的 window 根内容视图向上查找，所以挂在 decorView 上
        attachComposeOwners(listOfNotNull(window?.decorView, binding.composeView), this, this, composeViewModelStore)
        binding.composeView.setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        binding.composeView.setContent { AutoTheme { Content() } }
    }
}

/**
 * 给视图挂上 Compose 所需的 ViewTree 所有者。悬浮窗（Service 宿主）下 Dialog 的 decorView
 * 不一定已挂好，ComposeView 从窗口根内容视图向上查找，缺失就会抛 ViewTreeLifecycleOwner not found。
 */
internal fun attachComposeOwners(
    views: List<View>,
    lifecycle: androidx.lifecycle.LifecycleOwner,
    savedState: androidx.savedstate.SavedStateRegistryOwner,
    store: androidx.lifecycle.ViewModelStoreOwner,
) = views.forEach { v ->
    v.setViewTreeLifecycleOwner(lifecycle)
    v.setViewTreeSavedStateRegistryOwner(savedState)
    v.setViewTreeViewModelStoreOwner(store)
}
