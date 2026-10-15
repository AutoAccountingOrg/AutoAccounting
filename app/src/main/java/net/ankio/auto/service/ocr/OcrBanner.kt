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
package net.ankio.auto.service.ocr

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeCircularProgressIndicator
import net.ankio.theme.compat.ThemeText

enum class OcrPhase { LOADING, SUCCESS, ERROR }

/** OCR 横幅状态：文字 + 阶段（加载/成功/失败），由 [OcrViews] 驱动 */
class OcrBannerState(text: String = "") {
    var text by mutableStateOf(text)
    var phase by mutableStateOf(OcrPhase.LOADING)
}

object OcrBannerTags {
    const val TEXT = "ocr_text"
    const val PROGRESS = "ocr_progress"
    const val SUCCESS = "ocr_success"
    const val ERROR = "ocr_error"
}

@Composable
fun OcrBanner(state: OcrBannerState) {
    val c = AnkioTheme.colorScheme
    ThemeCard(
        Modifier.fillMaxWidth().padding(start = 48.dp, end = 48.dp, top = 8.dp),
        shape = RoundedCornerShape(16.dp),
        containerColor = c.surfaceContainerHigh,
    ) {
        Row(
            Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (state.phase) {
                OcrPhase.LOADING -> ThemeCircularProgressIndicator(Modifier.size(20.dp).testTag(OcrBannerTags.PROGRESS))
                OcrPhase.SUCCESS -> ResultIcon(R.drawable.ic_check_circle, R.color.success, OcrBannerTags.SUCCESS)
                OcrPhase.ERROR -> ResultIcon(R.drawable.ic_error, R.color.danger, OcrBannerTags.ERROR)
            }
            ThemeText(state.text, AnkioTheme.textStyles.body2, c.onSurface, Modifier.testTag(OcrBannerTags.TEXT))
        }
    }
}

@Composable
private fun ResultIcon(icon: Int, color: Int, tag: String) = Image(
    painterResource(icon), null,
    Modifier.size(20.dp).testTag(tag),
    colorFilter = ColorFilter.tint(colorResource(color)),
)
