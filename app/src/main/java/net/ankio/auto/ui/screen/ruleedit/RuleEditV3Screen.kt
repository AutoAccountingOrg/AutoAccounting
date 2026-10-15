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

package net.ankio.auto.ui.screen.ruleedit

import android.webkit.WebView
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.BackTopBar
import net.ankio.auto.ui.screen.common.ThemedWebView
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeLinearProgressIndicator

const val RULE_EDITOR_URL = "file:///android_asset/rule/index.html"

object RuleEditTags { const val RUN = "ruleedit:run"; const val SAVE = "ruleedit:save"; const val AI = "ruleedit:ai"; const val BUSY = "ruleedit:busy" }

enum class RuleEditAction { RUN, SAVE, AI }

/**
 * 规则编辑（WebView 表单）。工具栏动作需要先从 WebView 取表单，
 * 所以交给宿主 [onAction]，宿主取到表单后调用 ViewModel。
 */
@Composable
fun RuleEditV3Screen(
    vm: RuleEditV3ViewModel,
    onBack: () -> Unit,
    onAction: (RuleEditAction) -> Unit,
    configureWeb: (WebView) -> Unit = {},
    showWeb: Boolean = true,
) {
    val c = AnkioTheme.colorScheme
    val enabled = vm.busy == null
    Column(Modifier.fillMaxSize()) {
        BackTopBar(stringResource(R.string.title_rule_edit), onBack) {
            ThemeIconButton(onClick = { onAction(RuleEditAction.RUN) }, modifier = Modifier.testTag(RuleEditTags.RUN), enabled = enabled) {
                ThemeIcon(R.drawable.play_arrow, stringResource(R.string.action_run), tint = c.onSurface)
            }
            ThemeIconButton(onClick = { onAction(RuleEditAction.SAVE) }, modifier = Modifier.testTag(RuleEditTags.SAVE), enabled = enabled) {
                ThemeIcon(R.drawable.ic_save, stringResource(R.string.btn_save), tint = c.onSurface)
            }
            ThemeIconButton(onClick = { onAction(RuleEditAction.AI) }, modifier = Modifier.testTag(RuleEditTags.AI), enabled = enabled) {
                ThemeIcon(R.drawable.ic_ai, stringResource(R.string.ai_assist), tint = c.onSurface)
            }
        }
        if (!enabled) ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth().testTag(RuleEditTags.BUSY))
        if (showWeb) {
            ThemedWebView(RULE_EDITOR_URL, onReady = { wv -> vm.onWebReady { js -> wv.evaluateJavascript(js, null) } },
                modifier = Modifier.fillMaxSize(), configure = configureWeb)
        }
    }
}
