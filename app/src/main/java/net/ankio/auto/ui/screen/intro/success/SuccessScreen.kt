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

package net.ankio.auto.ui.screen.intro.success

import androidx.compose.ui.platform.testTag
import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import android.graphics.RadialGradient
import android.graphics.Shader
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import net.ankio.auto.R
import net.ankio.auto.ui.activity.HomeActivity
import net.ankio.auto.utils.CustomTabsHelper
import net.ankio.theme.AnkioTheme
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText

/**
 * 引导页 – 完成页面。
 *
 * 呼吸渐变背景 + 居中成功图标/标题/副标题 + 底部"开始使用"按钮。
 * 点击按钮后跳转到 HomeActivity 并标记引导完成。
 *
 * @param onCompleted 标记引导完成的回调（由 IntroViewModel.completeIntro 驱动）
 */
@Composable
fun SuccessScreen(onCompleted: () -> Unit, summary: String? = null) {
    val context = LocalContext.current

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

    val colors = AnkioTheme.colorScheme
    val primaryContainer = colors.primaryContainer.toArgb()
    val secondaryContainer = colors.secondaryContainer.toArgb()
    val lightColor =
        ColorUtils.blendARGB(primaryContainer, colors.surfaceContainerHigh.toArgb(), 0.25f)
    val darkColor = ColorUtils.blendARGB(secondaryContainer, colors.background.toArgb(), 0.25f)

    val matrix = remember { android.graphics.Matrix() }
    val paint = remember { android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG) }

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

                paint.shader = shader
                drawContext.canvas.nativeCanvas.drawRect(0f, 0f, w, h, paint)
            }
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ThemeIcon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = stringResource(R.string.success_desc),
                modifier = Modifier.size(96.dp),
                tint = colors.primary
            )
            Spacer(Modifier.height(20.dp))
            ThemeText(
                text = stringResource(R.string.success_title),
                style = AnkioTheme.textStyles.title1,
                color = colors.onBackground
            )
            Spacer(Modifier.height(4.dp))
            ThemeText(
                text = stringResource(R.string.success_subtitle),
                style = AnkioTheme.textStyles.body1,
                color = colors.onBackground.copy(alpha = 0.7f)
            )
            if (!summary.isNullOrBlank()) {
                Spacer(Modifier.height(8.dp))
                ThemeText(
                    text = summary,
                    style = AnkioTheme.textStyles.body2,
                    color = colors.primary,
                    modifier = Modifier.testTag(net.ankio.auto.ui.screen.intro.IntroProgress.SUMMARY_TAG),
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(0.7f)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val docUrl = stringResource(R.string.success_doc_url)
            ThemeSecondaryButton(
                onClick = { CustomTabsHelper.launchUrlOrCopy(docUrl) },
                modifier = Modifier.fillMaxWidth()
            ) {
                ThemeIcon(
                    imageVector = Icons.AutoMirrored.Filled.MenuBook,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.onSurface
                )
                Spacer(Modifier.width(8.dp))
                ThemeText(
                    stringResource(R.string.success_view_doc),
                    AnkioTheme.textStyles.body1,
                    colors.onSurface
                )
            }
            Spacer(Modifier.height(12.dp))
            ThemePrimaryButton(
                onClick = {
                    onCompleted()
                    val intent = Intent(context, HomeActivity::class.java)
                    context.startActivity(intent)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                ThemeText(
                    stringResource(R.string.success_button),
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
}

@PreviewAll
@Composable
private fun SuccessScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) { SuccessScreen(onCompleted = {}) }
}

