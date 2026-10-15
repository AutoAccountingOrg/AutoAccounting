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
package net.ankio.auto.ui.screen.loading

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCircularProgressIndicator
import net.ankio.theme.compat.ThemeText

object LoadingTags {
    const val ROOT = "loading_root"
    const val TEXT = "loading_text"
}

/** 阻塞式加载框内容：转圈 + 可选文字（文字为空时隐藏） */
@Composable
fun LoadingContent(text: String?) {
    val c = AnkioTheme.colorScheme
    Column(
        Modifier.testTag(LoadingTags.ROOT).widthIn(min = 120.dp)
            .background(c.surface, RoundedCornerShape(16.dp)).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        ThemeCircularProgressIndicator()
        if (!text.isNullOrEmpty()) {
            ThemeText(text, AnkioTheme.textStyles.body2, c.onSurface, Modifier.testTag(LoadingTags.TEXT))
        }
    }
}
