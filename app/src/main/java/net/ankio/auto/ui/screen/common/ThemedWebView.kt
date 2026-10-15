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

package net.ankio.auto.ui.screen.common

import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.viewinterop.AndroidView
import net.ankio.auto.ui.api.WebViewSupport
import net.ankio.theme.AnkioTheme

/**
 * Compose 版 WebView：加载 [url]，页面完成并注入主题色后回调 [onReady]（传入 WebView 以便执行 JS）。
 */
@Composable
fun ThemedWebView(url: String, onReady: (WebView) -> Unit, modifier: Modifier = Modifier, configure: (WebView) -> Unit = {}) {
    val dark = AnkioTheme.colorScheme.surface.luminance() < 0.5f
    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            WebView(ctx).also { wv ->
                WebViewSupport.setup(wv, dark) { onReady(wv) }
                configure(wv)
                wv.loadUrl(url)
            }
        },
        onRelease = { WebViewSupport.destroy(it) },
    )
}
