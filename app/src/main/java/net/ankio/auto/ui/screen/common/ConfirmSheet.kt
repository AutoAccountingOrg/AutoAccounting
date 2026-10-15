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

package net.ankio.auto.ui.screen.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.sheet.ThemeBottomSheet

object ConfirmTags { const val OK = "confirm_ok"; const val CANCEL = "confirm_cancel" }

/** 通用确认面板，替代 BottomSheetDialogBuilder 的确认用法 */
@Composable
fun ConfirmSheet(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmText: String = stringResource(R.string.ok),
    cancelText: String = stringResource(R.string.close),
) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    ThemeBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeText(title, text.title2, colors.onSurface)
            ThemeText(message, text.body1, colors.onSurface)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeSecondaryButton(onClick = onDismiss, text = cancelText,
                    modifier = Modifier.weight(1f).testTag(ConfirmTags.CANCEL))
                ThemePrimaryButton(onClick = onConfirm, text = confirmText,
                    modifier = Modifier.weight(1f).testTag(ConfirmTags.OK))
            }
        }
    }
}
