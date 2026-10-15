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

package net.ankio.auto.ui.screen.home.home

import androidx.compose.foundation.layout.Arrangement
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
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeTopAppBar

object HomeTags {
    const val EXPLORE = "home:explore"
    const val LOG = "home:log"
}

/**
 * 首页（规则引擎状态 + 本月收支 + 记账应用与快捷入口）。
 * 卡片以 slot 传入，便于 Fragment 宿主与将来的 Compose 导航复用、也便于测试。
 */
@Composable
fun HomePage(
    vm: HomeViewModel,
    onExplore: () -> Unit,
    onLog: () -> Unit,
    onOpenHelpDoc: () -> Unit,
    cards: @Composable () -> Unit,
) {
    val colors = AnkioTheme.colorScheme
    Column(Modifier.fillMaxSize()) {
        ThemeTopAppBar(stringResource(R.string.app_name), actions = {
            ThemeIconButton(onClick = onExplore, modifier = Modifier.testTag(HomeTags.EXPLORE)) {
                ThemeIcon(R.drawable.ic_explore, stringResource(R.string.title_home), tint = colors.onSurface)
            }
            ThemeIconButton(onClick = onLog, modifier = Modifier.testTag(HomeTags.LOG)) {
                ThemeIcon(R.drawable.menu_item_log, stringResource(R.string.title_log), tint = colors.onSurface)
            }
        })
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) { cards() }
    }
    when (val n = vm.notice) {
        HomeNotice.Canary -> ConfirmSheet(
            stringResource(R.string.canary_warning_title), stringResource(R.string.canary_warning_message),
            onConfirm = { vm.confirm() }, onDismiss = vm::dismiss,
            confirmText = stringResource(R.string.canary_warning_confirm),
            cancelText = stringResource(R.string.canary_warning_enable_debug),
        )
        HomeNotice.HelpDoc -> ConfirmSheet(
            stringResource(R.string.help_doc_reminder_title), stringResource(R.string.help_doc_reminder_message),
            onConfirm = { if (vm.confirm()) onOpenHelpDoc() }, onDismiss = vm::dismiss,
            confirmText = stringResource(R.string.help_doc_reminder_positive),
            cancelText = stringResource(R.string.help_doc_reminder_negative),
        )
        is HomeNotice.ServerMismatch -> ConfirmSheet(
            stringResource(R.string.server_error_restart_title),
            stringResource(R.string.server_error_version_message, n.serverVersion, n.appVersion),
            onConfirm = { vm.confirm() }, onDismiss = vm::dismiss,
            confirmText = stringResource(R.string.server_error_btn_ok),
        )
        HomeNotice.ServerUnreachable -> ConfirmSheet(
            stringResource(R.string.server_error_restart_title), stringResource(R.string.server_error_connection_message),
            onConfirm = { vm.confirm() }, onDismiss = vm::dismiss,
            confirmText = stringResource(R.string.server_error_btn_ok),
        )
        null -> Unit
    }
}
