/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
 */

package net.ankio.theme.toast

import android.app.Application
import android.content.Context
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.dp
import java.lang.ref.WeakReference
import net.ankio.theme.appExtraColors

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

    // 同时也缓存 Owner 以便销毁
    private var overlayRef: WeakReference<View>? = null
    private var ownerRef: WeakReference<ComposeOverlayOwner>? = null
    private var wmRef: WeakReference<WindowManager>? = null

    private val dismissRunnable = Runnable { dismissOverlay() }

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

        // 1. 创建 Owner 环境
        val owner = ComposeOverlayOwner()

        val composeView = ComposeView(ctx).apply {
            // 2. 绑定环境到视图树
            owner.attach(this)

            setContent {
                MaterialTheme(
                    colorScheme = net.ankio.theme.colorSchemeFromSeed(
                        0xFF6750A4.toInt(),
                        darkTheme
                    )
                ) {
                    OverlayToastContent(message, style, darkTheme, trailingContent)
                }
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = when (config.position) {
                Position.Top -> Gravity.TOP or Gravity.CENTER_HORIZONTAL
                Position.Center -> Gravity.CENTER
                Position.Bottom -> Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            }
            x = config.offsetX
            val d = ctx.resources.displayMetrics.density
            // 上下边距 80dp，避让状态栏/导航栏及安全区域
            // Top: 正 y 向下 = 远离顶部；Bottom: 正 y 向上 = 远离底部
            val edgeMarginPx = (80 * d).toInt()
            y = when (config.position) {
                Position.Top -> edgeMarginPx + config.offsetY
                Position.Center -> config.offsetY
                Position.Bottom -> edgeMarginPx - config.offsetY
            }
        }

        try {
            wm.addView(composeView, params)
            overlayRef = WeakReference(composeView)
            ownerRef = WeakReference(owner)
            wmRef = WeakReference(wm)
            mainHandler.postDelayed(dismissRunnable, 3000L)
        } catch (e: Exception) {
            owner.detach() // 失败也要清理
            Toast.makeText(ctx, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun dismissOverlay() {
        mainHandler.removeCallbacks(dismissRunnable)
        val view = overlayRef?.get()
        val wm = wmRef?.get()
        val owner = ownerRef?.get()

        overlayRef = null
        wmRef = null
        ownerRef = null

        if (view != null && wm != null) {
            runCatching {
                if (view.isAttachedToWindow) wm.removeViewImmediate(view)
            }
        }
        // 3. 关键：通知 Compose 引擎销毁，停止重组协程
        owner?.detach()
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
            Icon(icon, null, Modifier.size(24.dp), tint = textColor)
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