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

package net.ankio.auto.ui.screen.category

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.auto.ui.screen.common.CategoryUrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeFloatingActionButton
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.BillType

object CategoryTags {
    const val ADD = "category:add"
    const val SWITCH_BOOK = "category:switchBook"
    const val RESTORE = "category:restore"
    fun type(t: BillType) = "category:type:${t.name}"
    fun parent(id: Long) = "category:parent:$id"
    fun edit(id: Long) = "category:edit:$id"
    fun delete(id: Long) = "category:delete:$id"
    fun child(id: Long) = "category:child:$id"
    fun childDelete(id: Long) = "category:childDelete:$id"
    fun addChild(id: Long) = "category:addChild:$id"
}

/**
 * 分类管理：旧版 5 列网格 + 浮动二级面板改为可展开的一级分类卡片，
 * 二级分类以胶囊展示（点击编辑、关闭图标删除）。
 */
@Composable
fun CategoryScreen(
    vm: CategoryViewModel,
    onBack: () -> Unit,
    onSwitchBook: () -> Unit,
    onEdit: (CategoryEditTarget) -> Unit,
) {
    val c = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    Box(Modifier.fillMaxSize()) {
        ListPage(stringResource(R.string.title_category) + " · " + vm.book.name, onBack, actions = {
            ThemeIconButton(onClick = onSwitchBook, modifier = Modifier.testTag(CategoryTags.SWITCH_BOOK)) {
                ThemeIcon(R.drawable.ic_book, stringResource(R.string.action_switch_book), tint = c.onSurface)
            }
            ThemeIconButton(onClick = vm::requestRestore, modifier = Modifier.testTag(CategoryTags.RESTORE)) {
                ThemeIcon(R.drawable.ic_restore, stringResource(R.string.restore_default_categories), tint = c.onSurface)
            }
        }) {
            Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(BillType.Expend to R.string.expend_category, BillType.Income to R.string.income_category).forEach { (t, res) ->
                    TagChip(stringResource(res), Modifier.testTag(CategoryTags.type(t)), selected = vm.type == t, onClick = { vm.selectType(t) })
                }
            }
            if (vm.loaded && vm.parents.isEmpty()) EmptyHint()
            else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(vm.parents, key = { it.id }) { p ->
                    val kids = vm.children[p.remoteId]
                    ThemeCard(Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth().testTag(CategoryTags.parent(p.id)).clickable { vm.toggle(p) }
                            .padding(start = 16.dp, top = 6.dp, bottom = 6.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            CategoryUrlIcon(p.icon, Modifier.size(32.dp))
                            Spacer(Modifier.width(12.dp))
                            ThemeText(p.name.orEmpty(), text.body1, c.onSurface, Modifier.weight(1f))
                            ThemeIconButton(onClick = { onEdit(vm.editTarget(p)) }, modifier = Modifier.testTag(CategoryTags.edit(p.id))) {
                                ThemeIcon(Icons.Filled.Edit, stringResource(R.string.edit), tint = c.onSurfaceVariant)
                            }
                            ThemeIconButton(onClick = { vm.requestDelete(p) }, modifier = Modifier.testTag(CategoryTags.delete(p.id))) {
                                ThemeIcon(R.drawable.icon_delete, stringResource(R.string.delete), tint = c.error)
                            }
                            ThemeIcon(if (kids != null) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null, tint = c.onSurfaceVariant)
                        }
                        if (kids != null) FlowRow(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            kids.forEach { k ->
                                TagChip(k.name.orEmpty(), Modifier.testTag(CategoryTags.child(k.id)),
                                    onClick = { onEdit(vm.editTarget(k, p)) }, onClose = { vm.requestDelete(k) },
                                    closeModifier = Modifier.testTag(CategoryTags.childDelete(k.id)))
                            }
                            Row(Modifier.testTag(CategoryTags.addChild(p.id)).clickable { onEdit(vm.editTarget(null, p)) }.padding(6.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                ThemeIcon(Icons.Filled.Add, null, tint = c.primary, modifier = Modifier.size(16.dp))
                                ThemeText(stringResource(R.string.add_category), text.body2, c.primary)
                            }
                        }
                    }
                }
            }
        }
        ThemeFloatingActionButton(onClick = { onEdit(vm.editTarget(null)) }, modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp).testTag(CategoryTags.ADD)) {
            ThemeIcon(Icons.Filled.Add, stringResource(R.string.add), tint = c.onPrimaryContainer)
        }
    }
    vm.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_category), stringResource(R.string.delete_category_message, it.name.orEmpty()), vm::confirmDelete, vm::cancelDelete)
    }
    if (vm.confirmRestore) {
        ConfirmSheet(stringResource(R.string.restore_default_categories_title), stringResource(R.string.restore_default_categories_message), vm::restoreDefaults, vm::cancelRestore)
    }
}
