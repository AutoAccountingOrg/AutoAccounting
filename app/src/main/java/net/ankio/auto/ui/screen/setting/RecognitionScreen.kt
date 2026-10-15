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

package net.ankio.auto.ui.screen.setting

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.BackTopBar
import net.ankio.auto.ui.screen.common.ResIcon
import net.ankio.auto.ui.screen.common.positionOf
import net.ankio.theme.settings.ThemeSettingClick

/** 设置 › 识别与规则 下的入口（原底部导航「数据」「规则」迁入此处） */
enum class RecognitionEntry(val icon: Int, val title: Int, val desc: Int) {
    Data(R.drawable.data_filter, R.string.title_data, R.string.recognition_desc_data),
    Rules(R.drawable.setting2_icon_rule, R.string.title_rule, R.string.recognition_desc_rule),
    Mapping(R.drawable.ic_swap_horiz, R.string.title_mapping, R.string.recognition_desc_mapping),
}

object RecognitionTags {
    fun entry(e: RecognitionEntry) = "recognition_${e.name}"
}

@Composable
fun RecognitionScreen(onBack: (() -> Unit)?, onOpen: (RecognitionEntry) -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BackTopBar(stringResource(R.string.setting_title_recognition), onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            val entries = RecognitionEntry.entries
            entries.forEachIndexed { i, e ->
                ThemeSettingClick(
                    title = stringResource(e.title),
                    summary = stringResource(e.desc),
                    onClick = { onOpen(e) },
                    startAction = { ResIcon(e.icon) },
                    position = positionOf(i, entries.size),
                    modifier = Modifier.testTag(RecognitionTags.entry(e)),
                )
            }
        }
    }
}
