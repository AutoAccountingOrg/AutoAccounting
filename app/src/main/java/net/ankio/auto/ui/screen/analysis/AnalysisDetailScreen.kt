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

package net.ankio.auto.ui.screen.analysis

import android.webkit.WebView
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.BackTopBar
import net.ankio.auto.ui.screen.common.ThemedWebView
import net.ankio.auto.utils.DateUtils
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import kotlinx.coroutines.launch
import net.ankio.theme.compat.ThemeText

object AnalysisTags { const val PRIVACY = "analysis:privacy"; const val SHARE = "analysis:share"; const val SUBTITLE = "analysis:subtitle" }

@Composable
fun AnalysisDetailScreen(
    vm: AnalysisDetailViewModel,
    onBack: () -> Unit,
    onShare: () -> Unit,
    configureWeb: (WebView) -> Unit = {},
    showWeb: Boolean = true,
    onShareImage: (androidx.compose.ui.graphics.ImageBitmap) -> Unit = {},
) {
    val c = AnkioTheme.colorScheme
    val task = vm.task
    Column(Modifier.fillMaxSize()) {
        BackTopBar(task?.title ?: stringResource(R.string.analysis_detail_title), onBack) {
            ThemeIconButton(onClick = vm::togglePrivacy, modifier = Modifier.testTag(AnalysisTags.PRIVACY)) {
                ThemeIcon(if (vm.privacy) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                    stringResource(R.string.setting_privacy), tint = c.onSurface)
            }
        }
        if (task != null) {
            ThemeText(DateUtils.formatTimeRange(LocalContext.current, task.startTime, task.endTime), AnkioTheme.design.type.rowSub,
                AnkioTheme.design.colors.muted, Modifier.padding(start = AnkioTheme.design.dimens.pageMargin + 4.dp, end = 16.dp, bottom = 8.dp).testTag(AnalysisTags.SUBTITLE))
        }
        if (vm.loading) ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        val content = vm.content
        val layer = androidx.compose.ui.graphics.rememberGraphicsLayer()
        val scope = androidx.compose.runtime.rememberCoroutineScope()
        if (content != null) Box(Modifier.fillMaxSize()) {
            when (content) {
                is AnalysisContent.Native -> Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    val bg = AnkioTheme.design.colors.bg
                    AnalysisReportContent(
                        content.report,
                        task?.let { DateUtils.formatTimeRange(LocalContext.current, it.startTime, it.endTime) }.orEmpty(),
                        vm.privacy, vm.footer,
                        Modifier.drawWithContent {
                            // 记录整段内容（含屏幕外部分）用于分享长图
                            layer.record { drawRect(bg); this@drawWithContent.drawContent() }
                            drawLayer(layer)
                        }.padding(top = 4.dp),
                    )
                }
                is AnalysisContent.Legacy -> if (showWeb) {
                    ThemedWebView("about:blank", onReady = { wv ->
                        wv.loadDataWithBaseURL(null, content.html, "text/html", "UTF-8", null)
                        vm.onWebReady { js -> wv.evaluateJavascript(js, null) }
                    }, modifier = Modifier.fillMaxSize(), configure = configureWeb)
                }
            }
            val share: () -> Unit = if (content is AnalysisContent.Native) {
                { scope.launch { onShareImage(layer.toImageBitmap()) } }
            } else onShare
            ThemeFloatingActionButton(onClick = share, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag(AnalysisTags.SHARE)) {
                ThemeIcon(R.drawable.menu_icon_share, stringResource(R.string.analysis_share_title), tint = c.onPrimaryContainer)
            }
        }
    }
}
