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
import androidx.annotation.StringRes
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import net.ankio.auto.ui.api.HostObservation
import net.ankio.auto.utils.CoroutineUtils
import net.ankio.auto.utils.SystemUtils.findLifecycleOwner
import net.ankio.theme.loading.ThemeLoadingDialog

/** 加载框：主题模块 [ThemeLoadingDialog] 的薄封装，负责线程切换与宿主生命周期 */
class LoadingUtils(private val context: Context) : DefaultLifecycleObserver {

    private val lifecycleOwner: LifecycleOwner = context.findLifecycleOwner()
    private val hostObservation = HostObservation(lifecycleOwner, this)
    private val dialog = ThemeLoadingDialog(context)

    /** 兼容旧调用 */
    constructor(activity: Activity) : this(activity as Context)

    val isShowing: Boolean get() = dialog.isShowing

    fun show(@StringRes text: Int) = show(context.getString(text))

    fun show(text: String? = null) {
        CoroutineUtils.runOnUiThread {
            if (lifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) return@runOnUiThread
            if (dialog.isShowing) return@runOnUiThread
            // 显示期间观察宿主：宿主销毁时自动关闭；close 时移除，避免实例被 Activity 长期持有
            hostObservation.attach()
            dialog.show(text)
        }
    }

    fun setText(@StringRes text: Int) = setText(context.getString(text))

    fun setText(text: String?) {
        CoroutineUtils.runOnUiThread { dialog.setText(text) }
    }

    fun close() {
        CoroutineUtils.runOnUiThread {
            dialog.close()
            hostObservation.detach()
        }
    }

    override fun onDestroy(owner: LifecycleOwner) {
        close()
    }
}
