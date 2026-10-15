/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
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

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import net.ankio.theme.compat.ThemeSurface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.CompositionLocalProvider
import net.ankio.auto.storage.Logger
import net.ankio.theme.AnkioTheme
import net.ankio.theme.LocalUiMode
import net.ankio.theme.UiMode
import net.ankio.theme.AutoTheme
import net.ankio.theme.ThemeSettings

/**
 * Compose 体系的基础 Activity，完全不依赖 XML 主题。
 *
 * 职责：
 * 1. 沉浸式系统栏（edge-to-edge）
 * 2. 自动包裹 AutoTheme
 * 3. 提供 Activity 跳转和协程便捷方法
 *
 * 子类只需实现 [Content] 提供 Composable 内容即可。
 */
abstract class BaseComposeActivity : ComponentActivity() {

    /** 应用用户选择的语言（PrefManager.language） */
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(net.ankio.auto.utils.LanguageUtils.initAppLanguage(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            CompositionLocalProvider(
                LocalUiMode provides UiMode.fromValue(ThemeSettings.uiMode),
            ) {
                AutoTheme {
                    ThemeSurface(
                        modifier = Modifier.fillMaxSize(),
                        color = AnkioTheme.colorScheme.surface,
                    ) {
                        Content()
                    }
                }
            }
        }
    }

    /** 子类实现此方法提供页面内容，已被 AutoTheme + ThemeSurface 包裹 */
    @Composable
    abstract fun Content()

    /**
     * 一行代码启动目标 Activity。
     *
     * @param finishCurrent 跳转后是否关闭当前页
     * @param builder 可选的 Intent 配置
     */
    inline fun <reified T : ComponentActivity> start(
        finishCurrent: Boolean = false,
        noinline builder: Intent.() -> Unit = {}
    ) {
        val intent = Intent(this, T::class.java).apply(builder)
        startActivity(intent)
        if (finishCurrent) finish()
    }

    /**
     * 在 Activity 生命周期内启动协程，统一异常处理。
     */
    protected fun launch(block: suspend CoroutineScope.() -> Unit) =
        lifecycleScope.launch(
            CoroutineExceptionHandler { _, _ -> },
            block = block
        ).apply {
            invokeOnCompletion { e ->
                when (e) {
                    null -> Unit
                    is kotlinx.coroutines.CancellationException ->
                        Logger.d("Coroutine cancelled: ${e.message}")

                    else ->
                        Logger.e("Coroutine exception in ${javaClass.simpleName}", e)
                }
            }
        }
}
