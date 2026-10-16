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
import net.ankio.theme.compat.ThemeText

object AnalysisTags { const val PRIVACY = "analysis:privacy"; const val SHARE = "analysis:share"; const val SUBTITLE = "analysis:subtitle" }

@Composable
fun AnalysisDetailScreen(
    vm: AnalysisDetailViewModel,
    onBack: () -> Unit,
    onShare: () -> Unit,
    configureWeb: (WebView) -> Unit = {},
    showWeb: Boolean = true,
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
        if (content != null) Box(Modifier.fillMaxSize()) {
            if (showWeb) {
                val url = if (content is AnalysisContent.Json) ANALYSIS_JSON_URL else "about:blank"
                ThemedWebView(url, onReady = { wv ->
                    if (content is AnalysisContent.Legacy) wv.loadDataWithBaseURL(null, content.html, "text/html", "UTF-8", null)
                    vm.onWebReady { js -> wv.evaluateJavascript(js, null) }
                }, modifier = Modifier.fillMaxSize(), configure = configureWeb)
            }
            ThemeFloatingActionButton(onClick = onShare, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag(AnalysisTags.SHARE)) {
                ThemeIcon(R.drawable.menu_icon_share, stringResource(R.string.analysis_share_title), tint = c.onPrimaryContainer)
            }
        }
    }
}
