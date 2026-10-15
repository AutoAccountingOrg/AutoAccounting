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
package net.ankio.auto.ui.screen.assetmapedit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import net.ankio.auto.ui.screen.common.AssetIconByName
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeSwitch
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField
import org.ezbook.server.db.model.AssetsMapModel

object AssetMapEditorTags {
    const val RAW = "amap_raw"
    const val TARGET = "amap_target"
    const val REGEX = "amap_regex"
    const val SAVE = "amap_save"
    const val CANCEL = "amap_cancel"
}

/** 资产映射编辑状态：原始名 / 目标资产 / 是否正则 */
class AssetMapEditorState(private val model: AssetsMapModel) {
    var raw by mutableStateOf(model.name)
    var target by mutableStateOf(model.mapName)
    var regex by mutableStateOf(model.regex)

    val valid get() = raw.isNotEmpty() && target.isNotEmpty()

    /** 校验通过时把编辑结果写回模型并返回，否则 null */
    fun commit(): AssetsMapModel? = if (!valid) null else model.apply { name = raw; mapName = target; regex = this@AssetMapEditorState.regex }
}

@Composable
fun AssetMapEditor(state: AssetMapEditorState, onPickTarget: () -> Unit, onCancel: () -> Unit, onSave: () -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ThemeTextField(value = state.raw, onValueChange = { state.raw = it },
            modifier = Modifier.fillMaxWidth().testTag(AssetMapEditorTags.RAW), label = stringResource(R.string.map_input_raw))
        ThemeCard(Modifier.fillMaxWidth()) {
            Row(Modifier.fillMaxWidth().testTag(AssetMapEditorTags.TARGET).clickable(onClick = onPickTarget).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AssetIconByName(state.target, Modifier.size(28.dp))
                ThemeText(state.target.ifEmpty { stringResource(R.string.map_target) }, t.body1,
                    if (state.target.isEmpty()) c.onSurfaceVariant else c.onSurface)
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            ThemeText(stringResource(R.string.map_regex), t.body1, c.onSurface, Modifier.weight(1f))
            ThemeSwitch(checked = state.regex, onCheckedChange = { state.regex = it }, modifier = Modifier.testTag(AssetMapEditorTags.REGEX))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeSecondaryButton(onClick = onCancel, text = stringResource(R.string.cancel_msg), modifier = Modifier.weight(1f).testTag(AssetMapEditorTags.CANCEL))
            ThemePrimaryButton(onClick = onSave, text = stringResource(R.string.sure_msg), modifier = Modifier.weight(1f).testTag(AssetMapEditorTags.SAVE))
        }
    }
}
