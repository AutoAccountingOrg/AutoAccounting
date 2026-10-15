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

package net.ankio.auto.ui.screen.tagedit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField

object TagEditTags {
    const val NAME = "tagEdit:name"
    const val GROUP = "tagEdit:group"
    const val SAVE = "tagEdit:save"
    fun suggestion(g: String) = "tagEdit:group:$g"
}

@Composable
fun TagEditScreen(vm: TagEditViewModel, onBack: () -> Unit) {
    ListPage(stringResource(if (vm.isEditing) R.string.edit_tag else R.string.add_tag), onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val err = vm.nameError
            ThemeTextField(
                value = vm.name, onValueChange = vm::updateName,
                modifier = Modifier.fillMaxWidth().testTag(TagEditTags.NAME),
                label = stringResource(R.string.tag_name),
                isError = err != null,
                supportingText = err?.let { { ThemeText(stringResource(it), AnkioTheme.textStyles.body2, AnkioTheme.colorScheme.error) } },
            )
            ThemeTextField(
                value = vm.group, onValueChange = vm::updateGroup,
                modifier = Modifier.fillMaxWidth().testTag(TagEditTags.GROUP),
                label = stringResource(R.string.tag_group),
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                vm.suggestions.forEach { g ->
                    TagChip(g, Modifier.testTag(TagEditTags.suggestion(g)), selected = g == vm.group.trim(),
                        onClick = { vm.updateGroup(g) })
                }
            }
            ThemePrimaryButton(onClick = vm::save, text = stringResource(R.string.btn_save),
                modifier = Modifier.fillMaxWidth().testTag(TagEditTags.SAVE), enabled = vm.canSave)
        }
    }
}
