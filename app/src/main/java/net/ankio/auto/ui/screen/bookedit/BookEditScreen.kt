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

package net.ankio.auto.ui.screen.bookedit

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField

object BookEditTags {
    const val ICON = "bookEdit:icon"
    const val NAME = "bookEdit:name"
    const val SAVE = "bookEdit:save"
}

@Composable
fun BookEditScreen(vm: BookEditViewModel, onBack: () -> Unit, onPickIcon: () -> Unit) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    ListPage(stringResource(if (vm.isEditing) R.string.edit_book else R.string.add_book), onBack) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ThemeCard(Modifier.fillMaxWidth()) {
                Column(
                    Modifier.fillMaxWidth().testTag(BookEditTags.ICON).clickable(onClick = onPickIcon).padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    UrlIcon(vm.icon, R.drawable.default_book, Modifier.size(96.dp).clip(RoundedCornerShape(12.dp)))
                    ThemeText(stringResource(R.string.tap_to_select_icon), text.body2, colors.onSurfaceVariant)
                }
            }
            val err = vm.nameError
            ThemeTextField(
                value = vm.name, onValueChange = vm::updateName,
                modifier = Modifier.fillMaxWidth().testTag(BookEditTags.NAME),
                label = stringResource(R.string.book_name_hint),
                isError = err != null,
                supportingText = err?.let { { ThemeText(stringResource(it), text.body2, colors.error) } },
            )
            ThemePrimaryButton(
                onClick = vm::save,
                text = stringResource(if (vm.saving) R.string.saving else if (vm.isEditing) R.string.btn_save else R.string.btn_create),
                modifier = Modifier.fillMaxWidth().testTag(BookEditTags.SAVE), enabled = !vm.saving,
            )
        }
    }
}
