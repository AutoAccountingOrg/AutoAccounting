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

import androidx.compose.foundation.layout.height
import net.ankio.theme.settings.SettingCardPosition
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Box
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ResIcon
import net.ankio.auto.ui.screen.common.PageHeader
import net.ankio.auto.ui.screen.common.SectionLabel
import net.ankio.auto.ui.screen.common.positionOf
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeCircularProgressIndicator
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField
import net.ankio.theme.compat.ThemeTopAppBar
import net.ankio.theme.settings.ThemeSettingClick
import net.ankio.theme.sheet.ThemeBottomSheet

/** 设置首页分组（设计稿：记账 / 识别 / 应用） */
enum class SettingGroup(val title: Int) {
    Recording(R.string.setting_group_recording),
    Recognition(R.string.setting_group_recognition),
    App(R.string.setting_group_app),
}

/** 设置首页的分类入口 */
enum class SettingEntry(val icon: Int, val title: Int, val desc: Int, val group: SettingGroup) {
    Recording(R.drawable.ic_receipt_long, R.string.setting_title_recording, R.string.setting_desc_recording, SettingGroup.Recording),
    Interaction(R.drawable.ic_notifications, R.string.setting_title_interaction, R.string.setting_desc_interaction, SettingGroup.Recording),
    Recognition(R.drawable.setting2_icon_rule, R.string.setting_title_recognition, R.string.setting_desc_recognition, SettingGroup.Recognition),
    AiAssistant(R.drawable.ic_ai, R.string.setting_title_ai_assistant, R.string.setting_desc_ai_assistant, SettingGroup.Recognition),
    Appearance(R.drawable.setting2_icon_theme, R.string.setting_title_appearance, R.string.setting_desc_appearance, SettingGroup.App),
    DataManagement(R.drawable.setting2_icon_backup, R.string.setting_title_data_management, R.string.setting_desc_data_management, SettingGroup.App),
    System(R.drawable.setting2_icon_update, R.string.setting_title_system, R.string.setting_desc_system, SettingGroup.App),
    About(R.drawable.ic_info, R.string.setting_title_about, R.string.setting_desc_about, SettingGroup.App),
}

/** 设置首页分组之间的间距 */
internal val SETTING_GROUP_GAP = 16.dp

object SettingTags {
    const val PRO = "setting_pro"
    const val PURCHASE = "setting_purchase"
    const val CODE = "setting_code"
    const val ACTIVATE = "setting_activate"
    fun entry(e: SettingEntry) = "setting_${e.name}"
}

@Composable
fun SettingScreen(viewModel: SettingViewModel, onPurchase: () -> Unit, onOpen: (SettingEntry) -> Unit) {
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    Column(Modifier.fillMaxSize()) {
        PageHeader(stringResource(R.string.title_setting)) {
            ThemeIconButton(onClick = onPurchase, modifier = Modifier.testTag(SettingTags.PURCHASE)) {
                ThemeIcon(R.drawable.shopping_cart, stringResource(R.string.item_purchase), tint = AnkioTheme.design.colors.muted)
            }
        }
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            val a = viewModel.activation
            // 规则更新计划：与下方设置项一致的分组行（独立一组），图标用主色点缀，不再使用大面积色块
            ThemeSettingClick(
                title = stringResource(R.string.pro_rule_update_plan),
                summary = stringResource(a.text, *a.args.toTypedArray()),
                onClick = viewModel::openActivate,
                startAction = { ThemeIcon(R.drawable.ic_verified, null, Modifier.size(24.dp), tint = colors.primary) },
                position = SettingCardPosition.Single,
                modifier = Modifier.testTag(SettingTags.PRO),
            )
            SettingGroup.entries.forEach { g ->
                Spacer(Modifier.height(SETTING_GROUP_GAP))
                Box(Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp)) { SectionLabel(stringResource(g.title)) }
                val entries = SettingEntry.entries.filter { it.group == g }
                entries.forEachIndexed { i, e ->
                    ThemeSettingClick(
                        title = stringResource(e.title),
                        summary = stringResource(e.desc),
                        onClick = { onOpen(e) },
                        startAction = { ResIcon(e.icon) },
                        position = positionOf(i, entries.size),
                        modifier = Modifier.testTag(SettingTags.entry(e)),
                    )
                }
            }
        }
    }
    if (viewModel.showActivate) ActivateSheet(viewModel)
}

@Composable
private fun ActivateSheet(viewModel: SettingViewModel) {
    var code by remember { mutableStateOf("") }
    ThemeBottomSheet(onDismissRequest = viewModel::closeActivate) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeText(stringResource(R.string.pro_activate_dialog_title), AnkioTheme.textStyles.title2, AnkioTheme.colorScheme.onSurface)
            ThemeTextField(code, { code = it }, modifier = Modifier.fillMaxWidth().testTag(SettingTags.CODE), singleLine = true)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                ThemeSecondaryButton(onClick = viewModel::closeActivate, text = stringResource(R.string.btn_cancel),
                    modifier = Modifier.weight(1f), enabled = !viewModel.activating)
                if (viewModel.activating) ThemeCircularProgressIndicator(Modifier.size(24.dp))
                ThemePrimaryButton(onClick = { viewModel.activate(code) }, text = stringResource(R.string.btn_confirm),
                    modifier = Modifier.weight(1f).testTag(SettingTags.ACTIVATE), enabled = !viewModel.activating)
            }
        }
    }
}
