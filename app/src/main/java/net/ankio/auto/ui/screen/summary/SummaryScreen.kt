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

package net.ankio.auto.ui.screen.summary

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.BackTopBar
import net.ankio.auto.ui.screen.common.PeriodMenuButton
import net.ankio.auto.ui.screen.common.ThemedWebView
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemeText

object SummaryTags { const val PRIVACY = "summary_privacy"; const val LABEL = "summary_label" }

const val SUMMARY_URL = "file:///android_asset/summary/summary.html"

@Composable
fun SummaryScreen(viewModel: SummaryViewModel, onBack: () -> Unit, showWeb: Boolean = true) {
    val colors = AnkioTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        BackTopBar(stringResource(R.string.stat_title), onBack) {
            ThemeIconButton(onClick = viewModel::togglePrivacy, modifier = Modifier.testTag(SummaryTags.PRIVACY)) {
                ThemeIcon(if (viewModel.privacy) R.drawable.ic_visibility_off else R.drawable.ic_visibility,
                    stringResource(R.string.setting_privacy), tint = colors.onSurface)
            }
            PeriodMenuButton(viewModel.start, viewModel.end, onSelected = { s, e, l -> viewModel.setRange(s, e, l) })
        }
        ThemeText(viewModel.label, AnkioTheme.textStyles.body2, colors.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp).testTag(SummaryTags.LABEL))
        if (viewModel.loading) ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        if (showWeb) {
            ThemedWebView(SUMMARY_URL, onReady = { wv -> viewModel.runJs = { js -> wv.evaluateJavascript(js, null) } },
                modifier = Modifier.fillMaxSize())
        }
    }
}
