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

package net.ankio.auto.ui.screen.mapping

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.BackTopBar
import net.ankio.auto.ui.screen.common.LocalEmbeddedList
import net.ankio.auto.ui.screen.common.Segmented

/** 映射页的分段 */
enum class MappingTab(val title: Int) {
    Category(R.string.title_category_mapping),
    Asset(R.string.title_assets_map),
    CategoryRule(R.string.tab_category_rules);

    companion object {
        /** 未开启资产管理时不显示资产映射 */
        fun available(assetManage: Boolean) = entries.filter { it != Asset || assetManage }
    }
}

object MappingTags {
    fun tab(t: MappingTab) = "mapping:tab:${t.name}"
}

/**
 * 映射页：顶栏 + 分段控件；各分段内容以嵌入模式渲染（不再各自显示标题栏，仅保留操作按钮）。
 */
@Composable
fun MappingScreen(
    tabs: List<MappingTab>,
    initial: MappingTab,
    onBack: (() -> Unit)?,
    content: @Composable (MappingTab) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(if (initial in tabs) initial else tabs.first()) }
    Column(Modifier.fillMaxSize()) {
        BackTopBar(stringResource(R.string.title_mapping), onBack)
        Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Segmented(tabs, tab, { tab = it }, label = { stringResource(it.title) }, tag = { MappingTags.tab(it) })
        }
        Box(Modifier.weight(1f)) {
            CompositionLocalProvider(LocalEmbeddedList provides true) { key(tab) { content(tab) } }
        }
    }
}
