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

package net.ankio.auto.ui.screen.remark

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeTextField
import net.ankio.theme.compat.ThemeTopAppBar

object RemarkFormatTags {
    const val TEMPLATE = "remark_template"
    const val SAVE = "remark_save"
    fun placeholder(token: String) = "remark_placeholder_$token"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RemarkFormatScreen(
    viewModel: RemarkFormatViewModel,
    onBack: () -> Unit,
    onSaved: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        ThemeTopAppBar(
            title = stringResource(R.string.setting_bill_remark),
            navigationIcon = {
                ThemeIconButton(onClick = onBack) {
                    ThemeIcon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.a11y_back), tint = AnkioTheme.colorScheme.onSurface)
                }
            },
        )
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ThemeTextField(
                value = viewModel.template,
                onValueChange = viewModel::onTemplateChange,
                label = stringResource(R.string.setting_bill_remark),
                modifier = Modifier.fillMaxWidth().heightIn(min = 120.dp).testTag(RemarkFormatTags.TEMPLATE),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RemarkFormatViewModel.PLACEHOLDERS.forEach { token ->
                    ThemeSecondaryButton(
                        onClick = { viewModel.insert(token) },
                        text = token,
                        modifier = Modifier.testTag(RemarkFormatTags.placeholder(token)),
                    )
                }
            }
        }
        ThemePrimaryButton(
            onClick = { viewModel.save(); onSaved() },
            text = stringResource(R.string.btn_save),
            modifier = Modifier.fillMaxWidth().padding(16.dp).testTag(RemarkFormatTags.SAVE),
        )
    }
}
