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
import android.view.View
import android.webkit.WebView
import android.webkit.WebViewClient
import net.ankio.auto.R
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.theme.DynamicColors
import net.ankio.auto.ui.theme.toARGBHex
import net.ankio.auto.ui.theme.toHex
import net.ankio.auto.ui.utils.resToColor
import net.ankio.auto.utils.PrefManager

/**
 * WebView 通用初始化与主题色注入，供 BaseWebViewFragment 与 Compose 的 ThemedWebView 共用。
 */
object WebViewSupport {

    @SuppressLint("SetJavaScriptEnabled")
    fun setup(webView: WebView, isDark: Boolean, onReady: () -> Unit) = webView.apply {
        // 初始隐藏，防止夜间模式白屏闪烁
        visibility = View.INVISIBLE
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            allowContentAccess = true
            setSupportZoom(true)
            builtInZoomControls = false
            displayZoomControls = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        if (PrefManager.debugMode) WebView.setWebContentsDebuggingEnabled(true)
        var ready = false
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                if (ready) return
                ready = true
                evaluateJavascript(themeScript(isDark)) { visibility = View.VISIBLE }
                Logger.d("[WebView] Material 3 颜色已注入")
                onReady()
            }
        }
    }

    fun destroy(webView: WebView) = webView.apply {
        stopLoading()
        loadDataWithBaseURL(null, "", "text/html", "utf-8", null)
        clearHistory()
        removeAllViews()
        destroy()
    }

    /** 注入 Material 3 颜色变量的脚本 */
    fun themeScript(isDarkMode: Boolean): String {
        val isExpenseRed = PrefManager.isExpenseRed
        val incomeColor = if (isExpenseRed) R.color.success else R.color.danger
        val expenseColor = if (isExpenseRed) R.color.danger else R.color.success
        val vars = listOf(
            "bg" to DynamicColors.SurfaceContainerLowest.toHex(),
            "card" to DynamicColors.Surface.toHex(),
            "card-hover" to DynamicColors.SurfaceContainerLow.toHex(),
            "text" to DynamicColors.OnSurface.toHex(),
            "text-light" to DynamicColors.OnSurfaceVariant.toHex(),
            "text-muted" to DynamicColors.Outline.toHex(),
            "primary" to DynamicColors.Primary.toHex(),
            "primary-light" to DynamicColors.PrimaryContainer.toHex(),
            "secondary" to DynamicColors.Secondary.toHex(),
            "tertiary" to DynamicColors.Tertiary.toHex(),
            "on-primary" to DynamicColors.OnPrimary.toHex(),
            "on-secondary" to DynamicColors.OnSecondary.toHex(),
            "warning" to DynamicColors.Tertiary.toHex(),
            "warning-bg" to DynamicColors.TertiaryContainer.toHex(),
            "border" to DynamicColors.Outline.toHex(),
            "surface-variant" to DynamicColors.SurfaceVariant.toHex(),
            "outline" to DynamicColors.Outline.toHex(),
            "gradient-start" to DynamicColors.PrimaryContainer.toHex(),
            "gradient-end" to DynamicColors.Primary.toHex(),
            "danger" to R.color.danger.resToColor().toHex(),
            "danger-bg" to R.color.danger_bg.resToColor().toARGBHex(),
            "success" to R.color.success.resToColor().toHex(),
            "success-bg" to R.color.success_bg.resToColor().toARGBHex(),
            "income" to incomeColor.resToColor().toHex(),
            "expense" to expenseColor.resToColor().toHex(),
        ).joinToString("\n") { (k, v) -> "root.style.setProperty('--color-$k', '$v');" }
        val inc = incomeColor.resToColor().toHex()
        val exp = expenseColor.resToColor().toHex()
        return """
            (function() {
                window.__isDarkMode = $isDarkMode;
                const root = document.documentElement;
                $vars
                if (window.setThemeColors) { window.setThemeColors('$inc', '$exp'); }
            })();
        """.trimIndent()
    }
}
