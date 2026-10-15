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

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.viewbinding.ViewBinding
import net.ankio.auto.R
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.theme.DynamicColors
import net.ankio.auto.ui.theme.toARGBHex
import net.ankio.auto.ui.theme.toHex
import net.ankio.auto.ui.utils.resToColor
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.utils.ThemeUtils

/**
 * 通用的 WebView Fragment 基类
 * 封装了 WebView 的初始化、Material 3 颜色注入、生命周期管理等
 * 不强制要求统一布局，子类需提供 WebView 实例
 */
abstract class BaseWebViewFragment<VB : ViewBinding> : BaseFragment<VB>() {

    protected var isWebViewReady = false
        private set

    /**
     * 子类必须提供布局中的 WebView 实例
     */
    protected abstract fun getWebView(): WebView

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        setupWebView()
    }

    private fun setupWebView() {
        WebViewSupport.setup(getWebView(), ThemeUtils.isDark) {
            if (!isWebViewReady) {
                isWebViewReady = true
                onWebViewReady()
            }
        }
        loadInitialUrl()?.let { getWebView().loadUrl(it) }
    }

    /**
     * 获取初始加载的 URL
     */
    protected abstract fun loadInitialUrl(): String?

    /**
     * WebView 加载完成并注入颜色后的回调
     */
    protected open fun onWebViewReady() {}

    override fun onDestroyView() {
        try {
            WebViewSupport.destroy(getWebView())
        } catch (e: Exception) {
            Logger.e("WebView 销毁异常", e)
        }
        super.onDestroyView()
    }
}
