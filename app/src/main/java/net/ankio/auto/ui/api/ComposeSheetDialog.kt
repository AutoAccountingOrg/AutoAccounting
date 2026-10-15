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
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

/** Compose 底部弹窗（与 [BaseSheetDialog] 等价，保留名称以减少调用方改动） */
abstract class ComposeSheetDialog(context: Context) : BaseSheetDialog(context)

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
