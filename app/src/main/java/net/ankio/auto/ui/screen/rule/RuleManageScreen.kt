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

package net.ankio.auto.ui.screen.rule

import androidx.compose.material.icons.automirrored.outlined.Rule
import net.ankio.auto.ui.screen.common.EmptyHint
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import net.ankio.auto.ui.screen.common.Segmented
import net.ankio.auto.ui.screen.common.RowDivider
import net.ankio.auto.ui.screen.common.DesignChip
import net.ankio.auto.ui.screen.common.DesignCard
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.FilterDropdown
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.PagedLazyColumn
import net.ankio.auto.ui.screen.common.SearchField
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeCheckbox
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSwitch
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.db.model.CategoryRuleModel
import org.ezbook.server.db.model.RuleModel

object RuleTags {
    const val TAB_DATA = "rule:tab:data"
    const val TAB_CATEGORY = "rule:tab:category"
    const val SEARCH = "rule:search"
    const val ADD = "rule:add"
    const val BATCH = "rule:batch"
    const val SELECT_ALL = "rule:selectAll"
    const val BATCH_DELETE = "rule:batchDelete"
    fun enable(id: Int) = "rule:enable:$id"
    fun auto(id: Int) = "rule:auto:$id"
    fun edit(id: Int) = "rule:edit:$id"
    fun delete(id: Int) = "rule:delete:$id"
    fun catRow(id: Long) = "rule:cat:$id"
    fun catEdit(id: Long) = "rule:cat:edit:$id"
    fun catDelete(id: Long) = "rule:cat:delete:$id"
    fun catUp(id: Long) = "rule:cat:up:$id"
    fun catDown(id: Long) = "rule:cat:down:$id"
    fun chip(key: String) = "rule:chip:$key"
}

@Composable
fun RuleManageScreen(
    data: DataRulesViewModel,
    category: CategoryRulesViewModel,
    onBack: (() -> Unit)?,
    onEditRule: (RuleModel) -> Unit,
    onEditCategoryRule: (CategoryRuleModel?) -> Unit,
    /** 非空时固定显示该分段且隐藏分段控件（规则页=0，映射页分类规则=1） */
    fixedTab: Int? = null,
) {
    var tab by rememberSaveable { mutableIntStateOf(fixedTab ?: 0) }
    val c = AnkioTheme.colorScheme
    ListPage(stringResource(R.string.title_rule), onBack, actions = {
        if (tab == 0) ThemeIconButton(onClick = { if (data.searching) data.closeSearch() else data.openSearch() }, modifier = Modifier.testTag(RuleTags.SEARCH)) {
            if (data.searching) ThemeIcon(Icons.Filled.Close, stringResource(R.string.close), tint = c.onSurface)
            else ThemeIcon(R.drawable.menu_icon_search, stringResource(R.string.search_rules), tint = c.onSurface)
        }
    }) {
        // 设计稿：分段控件切换 识别规则 / 分类规则
        if (fixedTab == null) Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Segmented(
                listOf(0, 1), tab, { tab = it },
                label = { stringResource(if (it == 0) R.string.tab_data_rules else R.string.tab_category_rules) },
                tag = { if (it == 0) RuleTags.TAB_DATA else RuleTags.TAB_CATEGORY },
            )
        }
        if (tab == 0) DataRulesTab(data, onEditRule) else CategoryRulesTab(category, onEditCategoryRule)
    }
}

@Composable
private fun DataRulesTab(vm: DataRulesViewModel, onEdit: (RuleModel) -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    if (vm.searching) SearchField(vm.search, vm::onSearch)
    val typeLabels = stringArrayResource(R.array.rule_type_options)
    val creatorLabels = stringArrayResource(R.array.creator_options)
    // 设计稿：胶囊筛选（来源类型 + 创建者），应用为末尾下拉
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically,
    ) {
        val types = listOf("", "NOTICE", "DATA", "OCR")
        types.forEachIndexed { i, v -> DesignChip(typeLabels[i], vm.type == v, RuleTags.chip("type$v")) { vm.filterType(v) } }
        val creators = listOf("user", "system")
        creators.forEach { v ->
            DesignChip(creatorLabels[creators.indexOf(v) + 1], vm.creator == v, RuleTags.chip("creator$v")) { vm.filterCreator(if (vm.creator == v) "" else v) }
        }
        if (vm.apps.isNotEmpty()) FilterDropdown(vm.apps.firstOrNull { it.first == vm.app }?.second ?: vm.app,
            vm.apps.map { it.second to it.first }, { _, v -> vm.selectApp(v) })
    }
    @Suppress("UNUSED_VARIABLE") val v = vm.version
    PagedLazyColumn(vm.list, empty = {
        // 设计稿：搜索无结果时提示「没有匹配的规则 · 换个关键词…」
        val searchEmpty = vm.search.isNotEmpty()
        EmptyHint(title = stringResource(if (searchEmpty) R.string.empty_rule_search_title else R.string.empty_rule_title),
            hint = stringResource(if (searchEmpty) R.string.empty_rule_search_hint else R.string.empty_rule_hint),
            icon = androidx.compose.material.icons.Icons.AutoMirrored.Outlined.Rule)
    }) { rows ->
        items(rows, key = { it.id }) { r ->
            val system = r.creator == "system"
            val d = AnkioTheme.design
            // 设计稿：规则名 + 来源说明，右侧启用开关；下方为自动记录与编辑操作
            DesignCard {
                Column(Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            ThemeText(r.name, d.type.rowTitle, d.colors.text, maxLines = 2)
                            val type = stringResource(when (r.type.lowercase()) {
                                "data" -> R.string.data_type_app; "ocr" -> R.string.data_type_ocr; else -> R.string.data_type_notice
                            })
                            ThemeText("$type · " + stringResource(if (system) R.string.rule_type_cloud else R.string.rule_type_local), d.type.rowSub, d.colors.muted)
                        }
                        ThemeSwitch(r.enabled, { vm.setEnabled(r, it) }, Modifier.testTag(RuleTags.enable(r.id)))
                    }
                    ruleDescriptionRes(r)?.let { ThemeText(stringResource(it, r.name), d.type.rowSub, d.colors.muted) }
                    RowDivider(0.dp)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ThemeText(stringResource(R.string.auto_record_label), d.type.rowSub, d.colors.text)
                        Spacer(Modifier.width(6.dp))
                        ThemeSwitch(r.autoRecord, { vm.setAutoRecord(r, it) }, Modifier.testTag(RuleTags.auto(r.id)))
                        Spacer(Modifier.weight(1f))
                        if (!system) {
                            ThemeIconButton(onClick = { onEdit(r) }, modifier = Modifier.testTag(RuleTags.edit(r.id))) {
                                ThemeIcon(R.drawable.icon_edit, stringResource(R.string.edit), tint = c.primary)
                            }
                            ThemeIconButton(onClick = { vm.requestDelete(r) }, modifier = Modifier.testTag(RuleTags.delete(r.id))) {
                                ThemeIcon(R.drawable.icon_delete, stringResource(R.string.delete_rule), tint = c.error)
                            }
                        }
                    }
                }
            }
        }
    }
    vm.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_rule_title), stringResource(R.string.delete_rule_message, it.name), vm::confirmDelete, vm::cancelDelete,
            confirmText = stringResource(R.string.delete), cancelText = stringResource(R.string.cancel))
    }
}

/** 分类规则的只读描述 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryRuleSummary(spec: CategoryRuleSpec, modifier: Modifier = Modifier, onCondition: ((Int) -> Unit)? = null,
                        onConnector: ((Int) -> Unit)? = null, onBook: (() -> Unit)? = null, onCategory: (() -> Unit)? = null,
                        onRemark: (() -> Unit)? = null, trailing: @Composable () -> Unit = {}) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        ThemeText(stringResource(R.string.if_condition_true), t.body1, c.onSurface, Modifier.align(Alignment.CenterVertically))
        spec.conditions.forEachIndexed { i, cond ->
            if (i > 0) TagChip(stringResource(if (spec.isAnd(i)) R.string.and else R.string.or), Modifier.testTag("cond:join:$i"),
                onClick = onConnector?.let { { it(i) } })
            TagChip(cond["text"]?.toString().orEmpty(), Modifier.testTag("cond:$i"), selected = true, onClick = onCondition?.let { { it(i) } })
        }
        trailing()
        ThemeText(stringResource(R.string.condition_result_book), t.body1, c.onSurface, Modifier.align(Alignment.CenterVertically))
        TagChip(spec.book, Modifier.testTag("cond:book"), selected = true, onClick = onBook)
        ThemeText(stringResource(R.string.condition_result_category), t.body1, c.onSurface, Modifier.align(Alignment.CenterVertically))
        TagChip(spec.category, Modifier.testTag("cond:category"), selected = true, onClick = onCategory)
        ThemeText(stringResource(R.string.condition_result_remark), t.body1, c.onSurface, Modifier.align(Alignment.CenterVertically))
        TagChip(spec.remark.ifEmpty { stringResource(R.string.remark_empty) }, Modifier.testTag("cond:remark"), selected = true, onClick = onRemark)
    }
}

@Composable
private fun CategoryRulesTab(vm: CategoryRulesViewModel, onEdit: (CategoryRuleModel?) -> Unit) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (vm.selecting) Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeIconButton(onClick = vm::exitSelection) { ThemeIcon(Icons.Filled.Close, stringResource(R.string.cancel_msg), tint = c.onSurface) }
                TagChip(stringResource(if (vm.allSelected) R.string.cancel_select_all else R.string.select_all), Modifier.testTag(RuleTags.SELECT_ALL), onClick = vm::toggleAll)
                Spacer(Modifier.weight(1f))
                ThemePrimaryButton(vm::requestBatchDelete, stringResource(R.string.delete_data_count, vm.selected.size),
                    Modifier.testTag(RuleTags.BATCH_DELETE), enabled = vm.selected.isNotEmpty())
            } else Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.End) {
                TagChip(stringResource(R.string.batch_delete), Modifier.testTag(RuleTags.BATCH), onClick = vm::enterSelection)
            }
            PagedLazyColumn(vm.list, empty = {
                EmptyHint(title = stringResource(R.string.empty_rule_title), hint = stringResource(R.string.empty_rule_hint),
                    icon = androidx.compose.material.icons.Icons.AutoMirrored.Outlined.Rule)
            }) { rows ->
                itemsIndexed(rows, key = { _, r -> r.id }) { i, r ->
                    val spec = CategoryRuleSpec.parse(r.element)
                    DesignCard(Modifier.testTag(RuleTags.catRow(r.id))) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                            if (vm.selecting) ThemeCheckbox(r.id in vm.selected, { vm.toggle(r.id) })
                            Column(Modifier.weight(1f)) {
                                if (r.creator != "user") ThemeText(stringResource(R.string.auto_create), t.body2, c.primary)
                                CategoryRuleSummary(spec)
                            }
                            if (!vm.selecting) Column {
                                ThemeIconButton(onClick = { onEdit(r) }, modifier = Modifier.testTag(RuleTags.catEdit(r.id))) { ThemeIcon(R.drawable.icon_edit, stringResource(R.string.edit), tint = c.primary) }
                                ThemeIconButton(onClick = { vm.requestDelete(r) }, modifier = Modifier.testTag(RuleTags.catDelete(r.id))) { ThemeIcon(R.drawable.icon_delete, stringResource(R.string.delete), tint = c.error) }
                                ThemeIconButton(onClick = { vm.move(i, i - 1) }, modifier = Modifier.testTag(RuleTags.catUp(r.id)), enabled = i > 0) { ThemeIcon(Icons.Filled.KeyboardArrowUp, stringResource(R.string.a11y_move_up), tint = c.onSurface) }
                                ThemeIconButton(onClick = { vm.move(i, i + 1) }, modifier = Modifier.testTag(RuleTags.catDown(r.id)), enabled = i < rows.lastIndex) { ThemeIcon(Icons.Filled.KeyboardArrowDown, stringResource(R.string.a11y_move_down), tint = c.onSurface) }
                            }
                        }
                    }
                }
            }
        }
        if (!vm.selecting) ThemeFloatingActionButton(onClick = { onEdit(null) }, modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp).testTag(RuleTags.ADD)) {
            ThemeIcon(Icons.Filled.Add, stringResource(R.string.add), tint = c.onPrimary)
        }
    }
    vm.pendingDelete?.let { ConfirmSheet(stringResource(R.string.delete_data), stringResource(R.string.delete_msg), vm::confirmDelete, vm::cancelDelete) }
    if (vm.confirmBatch) ConfirmSheet(stringResource(R.string.batch_delete_title),
        pluralStringResource(R.plurals.batch_delete_confirm, vm.selected.size, vm.selected.size), vm::batchDelete, vm::cancelBatchDelete)
}
