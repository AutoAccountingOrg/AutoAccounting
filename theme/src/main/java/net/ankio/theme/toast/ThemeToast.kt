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

package net.ankio.theme.toast

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import java.lang.ref.WeakReference
import net.ankio.theme.appExtraColors

/**
 * 主题 Toast：支持悬浮窗或系统 Toast 回退。
 *
 * 使用前需调用 [init] 传入 Application。
 * 特性：位置可调、自定义风格、右侧内容、后来者优先。
 */
object ThemeToast {

    enum class Position { Top, Center, Bottom }

    enum class Style { Debug, Error, Success, Warning, Info }

    data class Config(
        val position: Position = Position.Bottom,
        val offsetX: Int = 0,
        val offsetY: Int = 0,
    ) {
        companion object {
            fun fromPosition(position: String) = Config(
                position = when (position.lowercase()) {
                    "top" -> Position.Top
                    "center" -> Position.Center
                    else -> Position.Bottom
                }
            )
        }
    }

    private var appContext: Context? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var overlayRef: WeakReference<View>? = null
    private var wmRef: WeakReference<WindowManager>? = null
    private val dismissRunnable = Runnable { dismissOverlay() }

    /** 初始化，传入 Application。应在 Application.onCreate 中调用。 */
    fun init(application: Application) {
        appContext = application.applicationContext
    }

    fun show(
        message: String,
        style: Style = Style.Info,
        config: Config = Config(),
        trailingContent: (@Composable () -> Unit)? = null,
    ) {
        val ctx = appContext ?: return
        mainHandler.post {
            dismissOverlay()
            tryShowOverlay(ctx, message, style, config, trailingContent)
        }
    }

    private fun tryShowOverlay(
        ctx: Context,
        message: String,
        style: Style,
        config: Config,
        trailingContent: (@Composable () -> Unit)?,
    ) {
        val wm = ctx.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val darkTheme =
            (ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        val composeView = ComposeView(ctx).apply {
            setContent {
                MaterialTheme(
                    colorScheme = net.ankio.theme.colorSchemeFromSeed(
                        0xFF6750A4.toInt(),
                        darkTheme
                    )
                ) {
                    OverlayToastContent(
                        message = message,
                        style = style,
                        darkTheme = darkTheme,
                        trailingContent = trailingContent,
                    )
                }
            }
        }

        val gravity = when (config.position) {
            Position.Top -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
            Position.Center -> Gravity.CENTER
            Position.Bottom -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT,
        ).apply {
            this.gravity = gravity
            x = config.offsetX
            val d = ctx.resources.displayMetrics.density
            y = when (config.position) {
                Position.Top -> (56 * d).toInt() + config.offsetY
                Position.Center -> config.offsetY
                Position.Bottom -> (-56 * d).toInt() - config.offsetY
            }
        }

        try {
            wm.addView(composeView, params)
            overlayRef = WeakReference(composeView)
            wmRef = WeakReference(wm)
            mainHandler.postDelayed(dismissRunnable, 3000L)
        } catch (_: Exception) {
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun dismissOverlay() {
        mainHandler.removeCallbacks(dismissRunnable)
        val view = overlayRef?.get()
        val wm = wmRef?.get()
        overlayRef = null
        wmRef = null
        if (view != null && wm != null) {
            runCatching {
                if (view.isAttachedToWindow) wm.removeViewImmediate(view) else wm.removeView(view)
            }
        }
    }
}

@Composable
private fun OverlayToastContent(
    message: String,
    style: ThemeToast.Style,
    darkTheme: Boolean,
    trailingContent: (@Composable () -> Unit)?,
) {
    val extra = appExtraColors(darkTheme)
    val (bgColor, textColor, icon) = when (style) {
        ThemeToast.Style.Debug -> Triple(extra.debug.text, Color.White, Icons.Rounded.Notifications)
        ThemeToast.Style.Error -> Triple(extra.error.text, Color.White, Icons.Rounded.Warning)
        ThemeToast.Style.Success -> Triple(extra.success.text, Color.White, Icons.Rounded.Check)
        ThemeToast.Style.Warning -> Triple(extra.warning.text, Color.White, Icons.Rounded.Warning)
        ThemeToast.Style.Info -> Triple(extra.info.text, Color.White, Icons.Rounded.Info)
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = bgColor,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .widthIn(max = 520.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, Modifier.size(24.dp), tint = textColor)
            Text(
                message,
                color = textColor,
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.weight(1f, fill = false)
            )
            trailingContent?.invoke()
        }
    }
}
