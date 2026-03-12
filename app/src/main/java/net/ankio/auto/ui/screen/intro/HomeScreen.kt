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

package net.ankio.auto.ui.screen.intro

import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import net.ankio.auto.R
import androidx.compose.ui.tooling.preview.PreviewParameter
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

@PreviewAll
@Composable
private fun HomeScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) { HomeScreen(onStart = {}) }
}

/**
 * 引导页 – 首页欢迎页面。
 *
 * 呼吸渐变背景 + 居中 Logo/标题 + 底部"开始"按钮，
 * 还原原版 IntroPageHomeFragment + BreathingGradientView。
 *
 * @param onStart 点击"开始"按钮的回调
 */
@Composable
fun HomeScreen(onStart: () -> Unit) {
    /* ── 呼吸动画进度 0→1，5s 一圈无限循环 ── */
    val transition = rememberInfiniteTransition(label = "breathing")
    val progress by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "breathingProgress"
    )

    /* 渐变色取自主题，避免硬编码白/黑 */
    val colors = AnkioTheme.colorScheme
    val primaryContainer = colors.primaryContainer.toArgb()
    val secondaryContainer = colors.secondaryContainer.toArgb()
    val lightColor =
        ColorUtils.blendARGB(primaryContainer, colors.surfaceContainerHigh.toArgb(), 0.25f)
    val darkColor = ColorUtils.blendARGB(secondaryContainer, colors.background.toArgb(), 0.25f)

    val matrix = android.graphics.Matrix()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .drawBehind {
                val w = size.width
                val h = size.height
                val radius = max(w, h) * 0.75f

                val shader = RadialGradient(
                    w / 2f, h / 2f, radius,
                    intArrayOf(lightColor, primaryContainer, secondaryContainer, darkColor),
                    floatArrayOf(0f, 0.3f, 0.7f, 1f),
                    Shader.TileMode.CLAMP
                )

                val angle = progress * (2 * Math.PI).toFloat()
                val cxOff = w * 0.25f * cos(angle)
                val cyOff = h * 0.25f * sin(angle)
                matrix.setTranslate(cxOff, cyOff)
                shader.setLocalMatrix(matrix)

                drawContext.canvas.nativeCanvas.drawRect(
                    0f, 0f, w, h,
                    android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                        this.shader = shader
                    }
                )
            }
    ) {
        /* ── 居中内容：Logo + 标题 + 副标题 ── */
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher),
                contentDescription = stringResource(R.string.app_name),
                modifier = Modifier
                    .size(96.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
            Spacer(Modifier.height(20.dp))
            ThemeText(
                text = stringResource(R.string.intro_title),
                style = AnkioTheme.textStyles.title1,
                color = colors.onBackground
            )
            Spacer(Modifier.height(4.dp))
            ThemeText(
                text = stringResource(R.string.intro_subtitle),
                style = AnkioTheme.textStyles.body1,
                color = colors.onBackground.copy(alpha = 0.7f)
            )
        }

        /* ── 底部"开始"按钮 ── */
        ThemePrimaryButton(
            onClick = onStart,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.7f)
                .padding(bottom = 32.dp)
        ) {
            ThemeText(
                stringResource(R.string.get_started),
                AnkioTheme.textStyles.body1,
                colors.onPrimary
            )
            Spacer(Modifier.width(8.dp))
            ThemeIcon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = colors.onPrimary
            )
        }
    }
}
