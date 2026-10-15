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

package net.ankio.auto.ui.screen.dataeditor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField

object DataEditorTags {
    const val CONTENT = "de:content"; const val RAW = "de:raw"; const val TARGET = "de:target"
    const val REPLACE = "de:replace"; const val OK = "de:ok"; const val CANCEL = "de:cancel"
}

/** 上传前脱敏编辑：关键词替换 */
class DataEditorState(initial: String) {
    var content by mutableStateOf(initial)
    var raw by mutableStateOf("")
    var target by mutableStateOf("")

    /** 执行替换，失败返回提示字符串资源 */
    fun replace(): Int? {
        if (raw.isEmpty() || target.isEmpty()) return R.string.no_empty
        if (!content.contains(raw)) return R.string.no_replace
        content = content.replace(raw, target)
        return null
    }
}

@Composable
fun DataEditor(state: DataEditorState, onError: (Int) -> Unit, onConfirm: (String) -> Unit, onCancel: () -> Unit) {
    val c = AnkioTheme.colorScheme
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemeText(stringResource(R.string.data_editor), AnkioTheme.textStyles.title2, c.onSurface)
        ThemeTextField(state.content, { state.content = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp, max = 280.dp).testTag(DataEditorTags.CONTENT),
            label = stringResource(R.string.label_content))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeTextField(state.raw, { state.raw = it }, Modifier.weight(1f).testTag(DataEditorTags.RAW), label = stringResource(R.string.hint_raw))
            ThemeTextField(state.target, { state.target = it }, Modifier.weight(1f).testTag(DataEditorTags.TARGET), label = stringResource(R.string.hint_target))
        }
        ThemeSecondaryButton({ state.replace()?.let(onError) }, stringResource(R.string.btn_replace), Modifier.fillMaxWidth().testTag(DataEditorTags.REPLACE))
        Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeSecondaryButton(onCancel, stringResource(R.string.btn_cancel), Modifier.weight(1f).testTag(DataEditorTags.CANCEL))
            ThemePrimaryButton({ onConfirm(state.content) }, stringResource(R.string.btn_confirm), Modifier.weight(1f).testTag(DataEditorTags.OK))
        }
    }
}
