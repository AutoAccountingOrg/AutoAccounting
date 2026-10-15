/*
 * Copyright (C) 2024 ankio(ankio@ankio.net)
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

package net.ankio.auto.ui.utils

import android.app.Activity
import android.content.Context
import android.view.ViewGroup
import androidx.activity.ComponentDialog
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import net.ankio.auto.R
import net.ankio.auto.ui.api.HostObservation
import net.ankio.auto.ui.api.attachComposeOwners
import net.ankio.auto.ui.screen.loading.LoadingContent
import net.ankio.auto.utils.CoroutineUtils
import net.ankio.auto.utils.SystemUtils.findLifecycleOwner
import net.ankio.theme.AutoTheme

/**
 * 加载对话框工具类
 *
 * 设计原则（遵循Linus好品味）：
 * 1. 简化构造：支持Context，自动推断LifecycleOwner
 * 2. 生命周期管理：自动在生命周期结束时清理资源
 * 3. 向后兼容：保留Activity构造函数，支持渐进式迁移
 * 4. 消除特殊情况：统一的UI线程处理
 *
 * 使用方式：
 * ```kotlin
 * // 推荐方式：自动生命周期管理
 * val loading = LoadingUtils(context)
 * loading.show("加载中...")
 *
 * // 兼容方式：手动传入Activity
 * val loading = LoadingUtils(requireActivity())
 * loading.show("加载中...")
 * ```
 */
class LoadingUtils(private val context: Context) : DefaultLifecycleObserver {

    private val lifecycleOwner: LifecycleOwner = context.findLifecycleOwner()
    private val hostObservation = HostObservation(lifecycleOwner, this)
    private var dialog: ComponentDialog? = null
    private var message by mutableStateOf<String?>(null)

    /** 兼容旧调用 */
    constructor(activity: Activity) : this(activity as Context)

    fun show(@StringRes text: Int) = show(context.getString(text))

    fun show(text: String? = null) {
        CoroutineUtils.runOnUiThread {
            if (!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.INITIALIZED)) return@runOnUiThread
            if (dialog?.isShowing == true) return@runOnUiThread
            // 显示期间观察宿主：宿主销毁时自动关闭；close 时移除，避免实例被 Activity 长期持有
            hostObservation.attach()
            message = text
            dialog = ComponentDialog(context, R.style.CustomDialogTheme).apply {
                setCancelable(false)
                val content = ComposeView(context).apply {
                    setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
                    setContent { AutoTheme { LoadingContent(this@LoadingUtils.message) } }
                }
                setContentView(content, ViewGroup.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT))
                val store = object : ViewModelStoreOwner { override val viewModelStore = ViewModelStore() }
                attachComposeOwners(listOfNotNull(window?.decorView, content), this, this, store)
                show()
            }
        }
    }

    fun setText(@StringRes text: Int) = setText(context.getString(text))

    fun setText(text: String?) {
        CoroutineUtils.runOnUiThread { if (dialog?.isShowing == true) message = text }
    }

    fun close() {
        CoroutineUtils.runOnUiThread {
            dialog?.takeIf { it.isShowing }?.dismiss()
            dialog = null
            hostObservation.detach()
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        close()
    }
}
