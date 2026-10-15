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
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.annotation.CallSuper
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleService
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.screen.sheet.SheetChrome
import net.ankio.auto.ui.theme.DynamicColors
import net.ankio.auto.ui.utils.DisplayUtils
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.utils.SystemUtils.findLifecycleOwner
import net.ankio.auto.utils.toThemeCtx
import net.ankio.theme.AutoTheme
import kotlin.coroutines.cancellation.CancellationException

/**
 * 底部弹窗基类：窗口由 BottomSheetDialog 承载，内容与外观（圆角卡片/贴底面板）全部为 Compose。
 *
 * - 自动推断悬浮窗模式：宿主为 Service 时使用 TYPE_APPLICATION_OVERLAY
 * - 宿主销毁时自动关闭
 * - 子类只需实现 [Content]
 *
 * 保留 BottomSheetDialog 作为窗口：它在悬浮窗（无 Activity）下同样可用，并提供进出场动画与 IME 处理；
 * Compose 的 ModalBottomSheet 依赖 Activity 窗口，不适用于悬浮窗场景。
 *
 * ```kotlin
 * BaseSheetDialog.create<MyDialog>(context).show()
 * ```
 */
abstract class BaseSheetDialog(context: Context) :
    BottomSheetDialog(context, R.style.BottomSheetDialog), DefaultLifecycleObserver {

    private val hostLifecycleOwner: LifecycleOwner = context.findLifecycleOwner()
    private val isOverlay: Boolean = hostLifecycleOwner is LifecycleService
    private val hostObservation = HostObservation(hostLifecycleOwner, this)

    /** 带主题的上下文 */
    protected val ctx = context.toThemeCtx()

    private var onDismissCallback: (() -> Unit)? = null
    private var composeView: ComposeView? = null
    private val composeViewModelStore = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    /** 弹窗内容（已包裹 AutoTheme 与外观容器） */
    @Composable
    protected abstract fun Content()

    /** 在弹窗生命周期内启动协程；异常仅记录，不崩溃 */
    protected fun launch(block: suspend CoroutineScope.() -> Unit) {
        lifecycleScope.launch(CoroutineExceptionHandler { _, _ -> }, block = block).apply {
            invokeOnCompletion { e ->
                when (e) {
                    null -> Unit
                    is CancellationException -> Logger.d("Dialog协程已取消: ${e.message}")
                    else -> Logger.e("Dialog协程执行异常: ${javaClass.simpleName}", e)
                }
            }
        }
    }

    fun setOnDismiss(listener: () -> Unit): BaseSheetDialog {
        onDismissCallback = listener
        super.setOnDismissListener { onDismissCallback?.invoke() }
        return this
    }

    final override fun onDestroy(owner: LifecycleOwner) {
        hostObservation.detach()
        onDialogDestroy()
        dismiss()
    }

    /** 宿主销毁时的清理回调 */
    @CallSuper
    open fun onDialogDestroy() {
    }

    /** 外观参数（圆角卡片样式 + 背景色）；默认取用户设置与当前主题 */
    data class ChromeStyle(val round: Boolean, val background: Color)

    protected open fun chromeStyle() = ChromeStyle(PrefManager.uiRoundStyle, Color(DynamicColors.SurfaceColor3))

    open fun show(cancel: Boolean = false) {
        if (hostLifecycleOwner.lifecycle.currentState == Lifecycle.State.DESTROYED) {
            Logger.w("无法显示对话框：宿主生命周期已销毁")
            return
        }
        (ctx as? Activity)?.let {
            if (it.isFinishing || it.isDestroyed) {
                Logger.w("无法显示对话框：Activity 未运行")
                return
            }
        }
        Logger.d("显示对话框 - 悬浮窗模式: $isOverlay, 可取消: $cancel")
        // 仅在显示期间观察宿主（dismiss 时移除），避免已关闭的弹窗被 Activity 生命周期长期持有
        hostObservation.attach()

        val style = chromeStyle()
        val navBar = DisplayUtils.getNavigationBarHeight(ctx)
        val view = ComposeView(ctx).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            // 必须显式限定接收者：在 ComposeView.apply 内裸调 Content() 会解析为 ComposeView.Content()，无限递归
            setContent { AutoTheme { SheetChrome(style.round, navBar, style.background) { this@BaseSheetDialog.Content() } } }
        }
        composeView = view
        setContentView(view)
        // 悬浮窗模式下宿主是 Service，ComposeView 找不到 ViewTree owner；显式挂到 Dialog 自身
        // （Compose 从窗口根内容视图向上查找，所以 decorView 也要挂）
        attachComposeOwners(listOfNotNull(window?.decorView, view), this, this, composeViewModelStore)
        view.layoutParams = FrameLayout.LayoutParams(MATCH_PARENT, WRAP_CONTENT, Gravity.CENTER_HORIZONTAL)

        setCancelable(cancel)
        if (isOverlay) {
            window?.let { win ->
                runCatching {
                    win.attributes = win.attributes.apply { type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY }
                }.onFailure { Logger.e("设置窗口属性失败", it) }
            }
        }
        setupBottomSheet(view)
        super.show()
    }

    override fun show() {
        show(cancel = true)
    }

    /** 展开、禁拖拽、限高；输入法弹出时把面板顶起 */
    private fun setupBottomSheet(content: View) {
        val bottomSheet = content.parent as? View ?: return
        BottomSheetBehavior.from(bottomSheet).apply {
            isDraggable = false
            skipCollapsed = true
            state = BottomSheetBehavior.STATE_EXPANDED
            maxHeight = DisplayUtils.getRealScreenSize(ctx).y - DisplayUtils.getStatusBarHeight(ctx)
        }
        ViewCompat.setOnApplyWindowInsetsListener(bottomSheet) { _, insets ->
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            val imeHeight = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
            bottomSheet.updatePadding(
                bottom = if (imeVisible) imeHeight - DisplayUtils.getNavigationBarHeight(ctx) else 0
            )
            insets
        }
    }

    override fun dismiss() {
        runCatching {
            if (isShowing && window?.decorView?.isAttachedToWindow == true) {
                super.dismiss()
            } else {
                Logger.d("对话框未显示或窗口未附加，跳过关闭操作")
            }
        }.onFailure { Logger.e("关闭对话框出错", it) }
        composeView = null
        hostObservation.detach()
        // 释放弹窗内 ViewModel，避免随 Dialog 实例滞留
        composeViewModelStore.viewModelStore.clear()
    }

    companion object {
        inline fun <reified T : BaseSheetDialog> create(context: Context): T {
            val constructor = T::class.java.getDeclaredConstructor(Context::class.java)
            constructor.isAccessible = true
            return constructor.newInstance(context)
        }
    }
}
