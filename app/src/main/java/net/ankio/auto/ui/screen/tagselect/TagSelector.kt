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
package net.ankio.auto.ui.screen.tagselect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.db.model.TagModel

object TagSelectorTags {
    const val OK = "tagsel_ok"
    fun tag(name: String) = "tagsel:$name"
}

const val MAX_BILL_TAGS = 8
private const val DEFAULT_GROUP = "其他"

/** 全部标签 + 账单中已有但库中不存在的标签（归入“其他”），按分组聚合，保持出现顺序 */
fun groupTags(all: List<TagModel>, billTags: List<String>): List<Pair<String, List<String>>> {
    val known = all.map { it.name }.toSet()
    val merged = all + billTags.filter { it.isNotEmpty() && it !in known }.map { TagModel().apply { name = it; group = DEFAULT_GROUP } }
    return merged.distinctBy { it.name }.groupBy { it.group.ifEmpty { DEFAULT_GROUP } }
        .map { (g, l) -> g to l.map { it.name } }
}

class TagSelectorState(initial: List<String>, private val load: suspend () -> List<TagModel>, private val onLimit: (Int) -> Unit = {}) {
    var loading by mutableStateOf(true); private set
    var groups by mutableStateOf<List<Pair<String, List<String>>>>(emptyList()); private set
    var selected by mutableStateOf(initial.filter { it.isNotEmpty() }); private set

    suspend fun refresh() {
        loading = true
        groups = groupTags(runCatching { load() }.getOrDefault(emptyList()), selected)
        loading = false
    }

    /** 超过上限时不选中并回调 [onLimit] */
    fun toggle(name: String) {
        selected = when {
            name in selected -> selected - name
            selected.size >= MAX_BILL_TAGS -> { onLimit(MAX_BILL_TAGS); selected }
            else -> selected + name
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagSelector(state: TagSelectorState, onConfirm: (List<String>) -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        when {
            state.loading -> ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.groups.isEmpty() -> EmptyHint()
            else -> Column(Modifier.fillMaxWidth().heightIn(max = 420.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.groups.forEach { (g, names) ->
                    ThemeText(g, t.footnote1, c.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        names.forEach { n ->
                            TagChip(n, Modifier.testTag(TagSelectorTags.tag(n)), selected = n in state.selected, onClick = { state.toggle(n) })
                        }
                    }
                }
            }
        }
        ThemePrimaryButton({ onConfirm(state.selected) }, stringResource(R.string.btn_confirm), Modifier.fillMaxWidth().testTag(TagSelectorTags.OK))
    }
}
