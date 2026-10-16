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

package net.ankio.auto.ui.screen.prefs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonSkippableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.ResIcon
import net.ankio.auto.ui.screen.common.positionOf
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField
import net.ankio.theme.settings.SettingCardPosition
import net.ankio.theme.settings.ThemeSectionHeader
import net.ankio.theme.settings.ThemeSettingClick
import net.ankio.theme.settings.ThemeSettingDropdown
import net.ankio.theme.settings.ThemeSettingSwitch
import net.ankio.theme.sheet.ThemeBottomSheet

object PrefsTags {
    const val EDIT_FIELD = "prefs_edit_field"
    const val EDIT_OK = "prefs_edit_ok"
    fun item(key: String) = "pref_$key"
}

@Composable
fun PrefsScreen(title: String, controller: PrefsController, onBack: () -> Unit, header: @Composable () -> Unit = {}) {
    ListPage(title, onBack) {
        // 设计稿：二级设置页为纯文字分组卡片，灰色分区标题
        androidx.compose.runtime.CompositionLocalProvider(net.ankio.theme.settings.LocalSettingIcons provides false) {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
                header()
                controller.version // 读取以订阅变化
                controller.sections.forEach { s ->
                    ThemeSectionHeader(stringResource(s.title), Modifier.padding(top = 12.dp))
                    s.items.forEachIndexed { i, p -> PrefItem(p, controller, positionOf(i, s.items.size)) }
                }
            }
        }
    }
    controller.editing?.let { EditSheet(it, controller) }
}

// 摘要/可用性来自外部可变状态（PrefManager），参数不变也必须重算，否则 invalidate() 后摘要不刷新
@NonSkippableComposable
@Composable
private fun PrefItem(p: Pref, c: PrefsController, pos: SettingCardPosition) {
    val ctx = LocalContext.current
    val on = p.enabled()
    val m = Modifier.testTag(PrefsTags.item(p.key)).alpha(if (on) 1f else 0.38f)
    val icon: @Composable () -> Unit = { ResIcon(p.icon) }
    when (p) {
        is SwitchPref -> ThemeSettingSwitch(
            title = stringResource(p.title), checked = p.get(), onCheckedChange = { c.toggle(p, it) },
            startAction = icon, modifier = m, summary = p.dynamicSummary?.invoke(ctx) ?: p.summary?.let { stringResource(it) }, position = pos,
        )
        is ChoicePref -> {
            val opts = remember(p.key) { p.options(ctx) }
            val entries = opts.map { it.first }
            val values = opts.map { it.second }
            ThemeSettingDropdown(
                items = entries, selectedIndex = values.indexOf(p.get()).coerceAtLeast(0),
                onSelectedIndexChange = { c.choose(p, values[it]) }, title = stringResource(p.title),
                startAction = icon, position = pos, enabled = on, modifier = m,
            )
        }
        is ClickPref -> ThemeSettingClick(stringResource(p.title), { c.click(p) }, icon, m, p.summary(ctx), pos)
        is TextPref -> ThemeSettingClick(stringResource(p.title), { c.click(p) }, icon, m, p.summary(ctx), pos)
    }
}

@Composable
private fun EditSheet(p: TextPref, c: PrefsController) {
    var text by remember(p.key) { mutableStateOf(p.get()) }
    ThemeBottomSheet(onDismissRequest = c::cancelEdit) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            net.ankio.auto.ui.screen.common.SheetTitle(stringResource(p.title))
            p.summary(LocalContext.current)?.takeIf { it.isNotBlank() && !p.password }?.let { ThemeText(it, AnkioTheme.design.type.rowSub, AnkioTheme.design.colors.muted) }
            ThemeTextField(
                text, { text = it },
                modifier = Modifier.fillMaxWidth().testTag(PrefsTags.EDIT_FIELD),
                singleLine = !p.multiLine,
                placeholder = p.placeholder,
                visualTransformation = if (p.password) PasswordVisualTransformation() else VisualTransformation.None,
                keyboardOptions = when { p.numeric -> KeyboardOptions(keyboardType = KeyboardType.Number); p.password -> KeyboardOptions(keyboardType = KeyboardType.Password); else -> KeyboardOptions.Default },
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ThemeSecondaryButton(onClick = c::cancelEdit, text = stringResource(R.string.cancel_msg), modifier = Modifier.weight(1f))
                ThemePrimaryButton(onClick = { c.submitEdit(text) }, text = stringResource(R.string.sure_msg),
                    modifier = Modifier.weight(1f).testTag(PrefsTags.EDIT_OK))
            }
        }
    }
}
