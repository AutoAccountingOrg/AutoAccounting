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
import androidx.compose.ui.graphics.toArgb
import net.ankio.auto.autoApp
import net.ankio.theme.currentColorScheme
import net.ankio.auto.ui.utils.resToColor
import net.ankio.auto.utils.PrefManager

/**
 * WebView 通用初始化与主题色注入，供 Compose 的 ThemedWebView 使用。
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
                Logger.d("[WebView] Material 3 colors injected")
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
        val cs = currentColorScheme(autoApp)
        val vars = listOf(
            "bg" to cs.surfaceContainerLowest.toArgb().toHex(),
            "card" to cs.surface.toArgb().toHex(),
            "card-hover" to cs.surfaceContainerLow.toArgb().toHex(),
            "text" to cs.onSurface.toArgb().toHex(),
            "text-light" to cs.onSurfaceVariant.toArgb().toHex(),
            "text-muted" to cs.outline.toArgb().toHex(),
            "primary" to cs.primary.toArgb().toHex(),
            "primary-light" to cs.primaryContainer.toArgb().toHex(),
            "secondary" to cs.secondary.toArgb().toHex(),
            "tertiary" to cs.tertiary.toArgb().toHex(),
            "on-primary" to cs.onPrimary.toArgb().toHex(),
            "on-secondary" to cs.onSecondary.toArgb().toHex(),
            "warning" to cs.tertiary.toArgb().toHex(),
            "warning-bg" to cs.tertiaryContainer.toArgb().toHex(),
            "border" to cs.outline.toArgb().toHex(),
            "surface-variant" to cs.surfaceVariant.toArgb().toHex(),
            "outline" to cs.outline.toArgb().toHex(),
            "gradient-start" to cs.primaryContainer.toArgb().toHex(),
            "gradient-end" to cs.primary.toArgb().toHex(),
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

internal fun Int.toHex(): String = String.format("#%06X", 0xFFFFFF and this)

/** #RRGGBBAA（CSS 顺序，Alpha 在最后） */
internal fun Int.toARGBHex(): String =
    String.format("#%02X%02X%02X%02X", (this shr 16) and 0xFF, (this shr 8) and 0xFF, this and 0xFF, (this shr 24) and 0xFF)
