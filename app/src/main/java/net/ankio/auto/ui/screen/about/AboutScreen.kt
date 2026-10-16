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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.unit.sp
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.AnkioTheme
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
        androidx.compose.runtime.CompositionLocalProvider(net.ankio.theme.settings.LocalSettingIcons provides false) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            AboutHero()
            AboutController.sections.forEach { section ->
                SettingsGroup(stringResource(section.title), section.entries) { e, pos ->
                    ThemeSettingClick(
                        title = stringResource(e.title),
                        summary = stringResource(e.summary),
                        onClick = { controller.onClick(e) },
                        startAction = {},
                        position = pos,
                        modifier = Modifier.testTag(AboutTags.entry(e.key)),
                    )
                }
            }
        }
        }
    }
}

object AboutHeroTags { const val HERO = "about_hero" }

/** 设计稿：居中应用图标块 + 名称 + 版本 */
@Composable
private fun AboutHero() {
    val d = AnkioTheme.design
    Column(
        Modifier.fillMaxWidth().padding(vertical = 20.dp).testTag(AboutHeroTags.HERO),
        horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
    ) {
        net.ankio.auto.ui.screen.common.IconTile(R.drawable.icon_auto, size = 64.dp, radius = 18.dp)
        androidx.compose.foundation.layout.Spacer(Modifier.padding(top = 10.dp))
        ThemeText(stringResource(R.string.app_name), d.type.rowTitle.copy(fontSize = 18.sp), d.colors.text)
        ThemeText(net.ankio.auto.BuildConfig.VERSION_NAME, d.type.rowSub, d.colors.muted)
    }
}