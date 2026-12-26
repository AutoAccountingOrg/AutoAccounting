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

package net.ankio.auto.ui.api

import android.app.Activity
import android.content.Context
import androidx.annotation.CallSuper
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import net.ankio.auto.storage.Logger
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.utils.SystemUtils.findLifecycleOwner
import net.ankio.auto.utils.toThemeCtx
import net.ankio.theme.sheet.ThemeSheetShape
import net.ankio.theme.sheet.ThemeSheetWindow
import kotlin.coroutines.cancellation.CancellationException

/**
 * 底部弹窗基类：窗口、遮罩、动画与外观全部来自主题模块的 [ThemeSheetWindow]。
 *
 * - 自动推断悬浮窗模式：宿主为 Service 时使用 TYPE_APPLICATION_OVERLAY
 * - 宿主销毁时自动关闭
 * - 子类只需实现 [Content]
 *
 * ```kotlin
 * BaseSheetDialog.create<MyDialog>(context).show()
 * ```
 */
abstract class BaseSheetDialog(context: Context) : LifecycleOwner, DefaultLifecycleObserver {

    private val hostLifecycleOwner: LifecycleOwner = context.findLifecycleOwner()
    private val isOverlay: Boolean = hostLifecycleOwner is LifecycleService
    private val hostObservation = HostObservation(hostLifecycleOwner, this)

    /** 带主题的上下文 */
    protected val ctx = context.toThemeCtx()

    /** 兼容旧 Dialog API */
    val context: Context get() = ctx

    private var onDismissCallback: (() -> Unit)? = null

    private val sheet = ThemeSheetWindow(ctx, overlay = isOverlay).apply {
        onDismiss = {
            hostObservation.detach()
            onDismissCallback?.invoke()
        }
    }

    /** 当前显示周期的生命周期：关闭即 DESTROYED（其中启动的协程随之取消） */
    override val lifecycle: Lifecycle get() = sheet.lifecycle

    val isShowing: Boolean get() = sheet.isShowing

    /** 窗口类型（悬浮窗模式为 TYPE_APPLICATION_OVERLAY），供测试校验 */
    @VisibleForTesting
    internal val windowType: Int? get() = sheet.window?.attributes?.type

    /** 宿主窗口的返回事件分发（测试用） */
    @VisibleForTesting
    internal fun pressBack() = sheet.window?.let { (it.callback as? androidx.activity.ComponentDialog)?.onBackPressedDispatcher?.onBackPressed() }

    /** 弹窗内容（已包裹主题与外观容器） */
    @Composable
    protected abstract fun Content()

    /** 在弹窗生命周期内启动协程；异常仅记录，不崩溃 */
    protected fun launch(block: suspend CoroutineScope.() -> Unit) {
        lifecycleScope.launch(CoroutineExceptionHandler { _, _ -> }, block = block).apply {
            invokeOnCompletion { e ->
                when (e) {
                    null -> Unit
                    is CancellationException -> Logger.d("Dialog coroutine cancelled: ${e.message}")
                    else -> Logger.e("Dialog coroutine error: ${javaClass.simpleName}", e)
                }
            }
        }
    }

    fun setOnDismiss(listener: () -> Unit): BaseSheetDialog {
        onDismissCallback = listener
        return this
    }

    final override fun onDestroy(owner: LifecycleOwner) {
        hostObservation.detach()
        onDialogDestroy()
        sheet.dismissNow()
    }

    /** 宿主销毁时的清理回调 */
    @CallSuper
    open fun onDialogDestroy() {
    }

    /** 全圆角卡片（true）或贴底顶圆角（false）；默认取用户设置 */
    protected open fun roundStyle(): Boolean = PrefManager.uiRoundStyle

    open fun show(cancel: Boolean = false) {
        if (hostLifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) {
            Logger.w("Cannot show dialog: host lifecycle destroyed")
            return
        }
        (ctx as? Activity)?.let {
            if (it.isFinishing || it.isDestroyed) {
                Logger.w("Cannot show dialog: activity is not running")
                return
            }
        }
        Logger.d("Show dialog: overlay=$isOverlay, cancelable=$cancel")
        // 仅在显示期间观察宿主（关闭时移除），避免已关闭的弹窗被宿主生命周期长期持有
        hostObservation.attach()
        sheet.cancelable = cancel
        sheet.shape = if (roundStyle()) ThemeSheetShape.FullyRounded else ThemeSheetShape.TopRounded
        runCatching { sheet.show { this@BaseSheetDialog.Content() } }
            .onFailure {
                Logger.e("Failed to show dialog", it)
                hostObservation.detach()
            }
    }

    fun show() {
        show(cancel = true)
    }

    /** 播放退场动画后关闭 */
    open fun dismiss() {
        sheet.requestDismiss()
    }

    companion object {
        inline fun <reified T : BaseSheetDialog> create(context: Context): T {
            val constructor = T::class.java.getDeclaredConstructor(Context::class.java)
            constructor.isAccessible = true
            return constructor.newInstance(context)
        }
    }
}
