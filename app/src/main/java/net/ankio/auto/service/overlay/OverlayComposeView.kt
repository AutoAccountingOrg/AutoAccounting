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
package net.ankio.auto.service.overlay

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import net.ankio.auto.ui.api.attachComposeOwners
import net.ankio.auto.utils.toThemeCtx
import net.ankio.theme.AutoTheme

/**
 * Service 悬浮窗中承载 Compose 的视图。
 *
 * 悬浮窗没有 Activity，ComposeView 找不到 ViewTree owner；这里自带一套
 * Lifecycle / SavedState / ViewModelStore，创建即 RESUMED，[destroy] 时销毁。
 * 需在主线程创建与销毁。
 */
class OverlayComposeView(context: Context, content: @Composable () -> Unit) {
    private val owner = OverlayOwner()

    val view: ComposeView = ComposeView(context.toThemeCtx()).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        attachComposeOwners(listOf(this), owner, owner, owner)
        setContent { AutoTheme { content() } }
    }

    val lifecycleState: Lifecycle.State get() = owner.lifecycle.currentState

    init {
        owner.start()
    }

    /** 窗口移除后调用，释放生命周期与 ViewModel */
    fun destroy() = owner.destroy()
}

private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val saved = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = saved.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    fun start() {
        saved.performRestore(null)
        registry.currentState = Lifecycle.State.RESUMED
    }

    fun destroy() {
        if (registry.currentState == Lifecycle.State.DESTROYED) return
        if (registry.currentState == Lifecycle.State.INITIALIZED) registry.currentState = Lifecycle.State.CREATED
        registry.currentState = Lifecycle.State.DESTROYED
        viewModelStore.clear()
    }
}
