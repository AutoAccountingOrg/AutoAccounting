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
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContract
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleCoroutineScope
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.compose.ui.platform.LocalContext
import net.ankio.auto.ui.nav.AppNavigator
import net.ankio.theme.AutoTheme
import net.ankio.theme.compat.ThemeSurface

/** NavHost 中当前可用的导航器（由宿主 Activity 提供） */
val LocalAppNavigator = compositionLocalOf<AppNavigator?> { null }

/**
 * 纯 Compose 页面（取代 ComposeFragment + AndroidFragment 宿主）。
 *
 * 生命周期即 NavBackStackEntry 的生命周期；保留 Fragment 风格的便捷成员
 * （requireContext / arguments / lifecycleScope / registerForActivityResult / onResume…），
 * 便于逐页迁移。实例随组合创建，配置变更后重建（与 Fragment 字段语义一致），
 * 需要跨配置保存的状态放在 ViewModel 中。
 */
abstract class ComposePage {
    private var host: ComponentActivity? = null
    private var owner: LifecycleOwner? = null
    private var navigator: AppNavigator? = null
    private val launchers = mutableListOf<PageLauncher<*, *>>()

    /** 页面参数（导航时传入的 Bundle，存于返回栈条目的 SavedStateHandle，可跨进程重建） */
    var arguments: Bundle? = null
        internal set

    val activity: ComponentActivity? get() = host
    fun requireActivity(): ComponentActivity = host ?: error("$this is not attached")
    fun requireContext(): Context = requireActivity()
    val resources: Resources get() = requireContext().resources
    fun getString(@StringRes id: Int): String = requireContext().getString(id)
    fun getString(@StringRes id: Int, vararg args: Any?): String = requireContext().getString(id, *args)
    fun startActivity(intent: Intent) = requireActivity().startActivity(intent)

    /** 页面（返回栈条目）的生命周期 */
    val viewLifecycleOwner: LifecycleOwner get() = owner ?: error("$this is not attached")
    val lifecycleScope: LifecycleCoroutineScope get() = viewLifecycleOwner.lifecycleScope

    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    /** 在主线程执行；页面已离开组合时丢弃（替代 Fragment 的 view?.post） */
    fun post(block: () -> Unit) { main.post { if (host != null) block() } }

    fun appNav(): AppNavigator = navigator ?: error("$this has no navigator")
    protected fun navigateUp() = appNav().back()

    open fun onResume() {}
    open fun onPause() {}
    open fun onStop() {}
    open fun onDestroy() {}

    /** 需在构造期（属性初始化）调用，组合时自动绑定到 Activity Result API */
    fun <I, O> registerForActivityResult(
        contract: ActivityResultContract<I, O>,
        callback: (O) -> Unit,
    ): PageLauncher<I, O> = PageLauncher(contract, callback).also { launchers += it }

    @Composable
    protected abstract fun Content()

    /** 由 NavHost 调用：绑定宿主/生命周期/启动器后渲染 [Content] */
    @Composable
    fun Render(navigator: AppNavigator?) {
        host = LocalContext.current.findComponentActivity()
        val lifecycleOwner = LocalLifecycleOwner.current
        owner = lifecycleOwner
        this.navigator = navigator
        launchers.forEach { it.Bind() }
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, e ->
                when (e) {
                    Lifecycle.Event.ON_RESUME -> onResume()
                    Lifecycle.Event.ON_PAUSE -> onPause()
                    Lifecycle.Event.ON_STOP -> onStop()
                    Lifecycle.Event.ON_DESTROY -> onDestroy()
                    else -> Unit
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                // 离开组合即释放对 Activity 的引用，避免泄漏
                host = null
            }
        }
        AutoTheme { ThemeSurface { Content() } }
    }
}

/** [ComposePage.registerForActivityResult] 返回的启动器 */
class PageLauncher<I, O> internal constructor(
    private val contract: ActivityResultContract<I, O>,
    private val callback: (O) -> Unit,
) {
    private var delegate: ActivityResultLauncher<I>? = null

    fun launch(input: I) = (delegate ?: error("launcher is not bound")).launch(input)

    @Composable
    internal fun Bind() {
        delegate = rememberLauncherForActivityResult(contract) { callback(it) }
    }
}

internal tailrec fun Context.findComponentActivity(): ComponentActivity = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> error("No ComponentActivity in context chain")
}
