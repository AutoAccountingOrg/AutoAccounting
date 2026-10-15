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
package net.ankio.auto.ui.screen.apppick

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCheckbox
import net.ankio.theme.compat.ThemeText

object AppPickerTags { fun row(pkg: String) = "apppick:$pkg" }

/** 记账应用条目（与 IAppAdapter 解耦，便于测试） */
data class AppEntry(val pkg: String, val name: String, val desc: String, val icon: String, val link: String, val installed: Boolean)

sealed interface AppClick {
    data class Select(val pkg: String) : AppClick
    data class OpenLink(val url: String) : AppClick
}

/** 未安装且有官网链接时打开链接，否则选中（与旧适配器一致） */
fun appClick(e: AppEntry): AppClick = if (!e.installed && e.link.isNotEmpty()) AppClick.OpenLink(e.link) else AppClick.Select(e.pkg)

@Composable
fun AppPicker(apps: List<AppEntry>, selected: String, onClick: (AppClick) -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
        items(apps, key = { it.pkg }) { a ->
            Row(Modifier.fillMaxWidth().testTag(AppPickerTags.row(a.pkg)).clickable { onClick(appClick(a)) }
                .padding(vertical = 10.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                UrlIcon(a.icon.takeIf { it.startsWith("http") }, R.drawable.ic_launcher,
                    Modifier.size(40.dp).alpha(if (a.installed) 1f else 0.45f))
                Column(Modifier.weight(1f)) {
                    ThemeText(a.name, t.body1, c.onSurface)
                    ThemeText(a.desc, t.footnote1, c.onSurfaceVariant)
                    ThemeText(a.pkg, t.footnote2, c.onSurfaceVariant)
                }
                ThemeCheckbox(checked = a.pkg == selected, onCheckedChange = { onClick(appClick(a)) })
            }
        }
    }
}
