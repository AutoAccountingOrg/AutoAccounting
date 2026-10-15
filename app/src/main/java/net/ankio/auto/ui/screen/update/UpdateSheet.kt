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
package net.ankio.auto.ui.screen.update

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText

object UpdateSheetTags {
    const val UPDATE = "update_go"
    const val LOG = "update_log"
}

/** 更新日志里的换行转为 <br>，以便 HTML 渲染（日志可能是纯文本或 HTML） */
fun updateLogHtml(log: String): String = if (log.contains('<')) log else log.replace("\n", "<br>")

@Composable
fun UpdateSheet(title: String, version: String, date: String, log: String, onUpdate: () -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeText(title, t.title3, c.onSurface)
            ThemeText(version, t.body1, c.primary, Modifier.weight(1f))
            ThemeText(date, t.footnote1, c.onSurfaceVariant)
        }
        Text(AnnotatedString.fromHtml(updateLogHtml(log)), style = t.body2, color = c.onSurface,
            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()).testTag(UpdateSheetTags.LOG))
        ThemePrimaryButton(onUpdate, stringResource(R.string.sure_update), Modifier.fillMaxWidth().testTag(UpdateSheetTags.UPDATE))
    }
}
