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
package net.ankio.auto.ui.screen.error

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText

object ErrorTags {
    const val SUMMARY = "error_summary"
    const val DETAIL = "error_detail"
    const val RESTART = "error_restart"
}

/** 从堆栈文本提取摘要：优先异常类名，否则第一个非空行，再否则 [fallback] */
fun errorSummary(msg: String, fallback: String): String {
    val lines = msg.split("\n")
    lines.firstOrNull { it.contains("Exception") || it.contains("Error") }
        ?.substringAfterLast(".")?.substringBefore(":")?.trim()
        ?.takeIf { it.isNotEmpty() }?.let { return it }
    return lines.firstOrNull { it.isNotBlank() } ?: fallback
}

/** 崩溃页：标题 + 摘要 + 可选中复制的完整堆栈 + 重启 */
@Composable
fun ErrorScreen(summary: String, detail: String, onRestart: () -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        ThemeText(stringResource(R.string.app_error_msg), t.title2, c.error)
        ThemeText(summary, t.body1, c.onSurface, Modifier.testTag(ErrorTags.SUMMARY))
        ThemeCard(Modifier.fillMaxWidth().weight(1f)) {
            SelectionContainer {
                ThemeText(
                    detail, t.footnote1, c.onSurfaceVariant,
                    Modifier.testTag(ErrorTags.DETAIL).verticalScroll(rememberScrollState()).padding(12.dp),
                )
            }
        }
        ThemePrimaryButton(onClick = onRestart, modifier = Modifier.fillMaxWidth().testTag(ErrorTags.RESTART)) {
            ThemeText(stringResource(R.string.restart), t.button, c.onPrimary)
        }
    }
}
