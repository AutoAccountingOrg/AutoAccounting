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

package net.ankio.auto.ui.screen.about

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.ResIcon
import net.ankio.auto.ui.screen.common.SettingsGroup
import net.ankio.theme.settings.ThemeSettingClick

object AboutTags { fun entry(key: String) = "about_$key" }

@Composable
fun AboutScreen(controller: AboutController, onBack: () -> Unit) {
    ListPage(stringResource(R.string.setting_title_about), onBack) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            AboutController.sections.forEach { section ->
                SettingsGroup(stringResource(section.title), section.entries) { e, pos ->
                    ThemeSettingClick(
                        title = stringResource(e.title),
                        summary = stringResource(e.summary),
                        onClick = { controller.onClick(e) },
                        startAction = { ResIcon(e.icon) },
                        position = pos,
                        modifier = Modifier.testTag(AboutTags.entry(e.key)),
                    )
                }
            }
        }
    }
}
