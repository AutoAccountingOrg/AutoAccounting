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
package net.ankio.auto.ui.screen.categoryselect

import androidx.compose.foundation.clickable
import org.ezbook.server.constant.BillType
import net.ankio.auto.ui.screen.common.Segmented
import net.ankio.auto.ui.screen.common.SheetTitle
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.auto.ui.screen.common.CategoryUrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.db.model.CategoryModel

object CategorySelectorTags {
    const val OK = "catsel_ok"
    const val TITLE = "catsel_title"
    fun type(name: String) = "catsel_type:$name"
    fun parent(id: Long) = "catsel_p:$id"
    fun child(id: Long) = "catsel_c:$id"
}

/** 分类选择状态；[load] 参数为父分类 remoteId（"-1" 为一级分类） */
/** 分类选择器可切换的收支类型 */
val CategoryTypes = listOf(BillType.Expend, BillType.Income)

/** 确认时若切换了收支 tab 返回新类型，否则 null */
fun changedType(initial: BillType, current: BillType): BillType? = current.takeIf { it != initial && it in CategoryTypes }

class CategorySelectorState(private val load: suspend (String) -> List<CategoryModel>) {
    var loading by mutableStateOf(true); private set
    var parents by mutableStateOf<List<CategoryModel>>(emptyList()); private set
    var children by mutableStateOf<List<CategoryModel>>(emptyList()); private set
    var parent by mutableStateOf<CategoryModel?>(null); private set
    var child by mutableStateOf<CategoryModel?>(null); private set

    private suspend fun safe(id: String) = runCatching { load(id) }.getOrDefault(emptyList())
        .filter { !it.isPanel() && !it.isAddBtn() }

    suspend fun refresh() {
        loading = true
        parents = safe("-1")
        loading = false
    }

    /** 选择一级分类：重置二级分类并加载其子分类 */
    suspend fun selectParent(p: CategoryModel) {
        if (parent?.id == p.id) return
        parent = p; child = null; children = emptyList()
        children = safe(p.remoteId)
    }

    /** 再次点击已选二级分类则取消 */
    fun toggleChild(c: CategoryModel) { child = if (child?.id == c.id) null else c }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategorySelector(
    state: CategorySelectorState,
    title: String? = null,
    type: BillType? = null,
    onTypeChange: ((BillType) -> Unit)? = null,
    onConfirm: (CategoryModel?, CategoryModel?) -> Unit,
) {
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // 设计稿：标题 + 支出/收入 分段切换
        if (title != null) SheetTitle(title, Modifier.testTag(CategorySelectorTags.TITLE))
        if (type != null && onTypeChange != null && type in CategoryTypes) {
            Segmented(CategoryTypes, type, onTypeChange,
                label = { stringResource(if (it == BillType.Income) R.string.float_income else R.string.float_expend) },
                tag = { CategorySelectorTags.type(it.name) })
        }
        when {
            state.loading -> ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            state.parents.isEmpty() -> EmptyHint()
            else -> LazyVerticalGrid(GridCells.Fixed(4), Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                items(state.parents, key = { it.id }) { p ->
                    val sel = state.parent?.id == p.id
                    val d = AnkioTheme.design
                    Column(
                        Modifier.padding(vertical = 6.dp).clip(RoundedCornerShape(12.dp))
                            .testTag(CategorySelectorTags.parent(p.id))
                            .clickable { scope.launch { state.selectParent(p) } }.padding(4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(d.dimens.quickIcon).clip(RoundedCornerShape(d.dimens.quickIconRadius))
                                .background(if (sel) d.colors.accent else d.colors.accentSoft).padding(9.dp),
                            contentAlignment = Alignment.Center,
                        ) { CategoryUrlIcon(p.icon, Modifier.fillMaxSize()) }
                        Spacer(Modifier.height(6.dp))
                        ThemeText(p.name.orEmpty(), d.type.caption, if (sel) d.colors.accent else d.colors.text, maxLines = 1)
                    }
                }
            }
        }
        if (state.children.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                state.children.forEach { ch ->
                    TagChip(ch.name.orEmpty(), Modifier.testTag(CategorySelectorTags.child(ch.id)),
                        selected = state.child?.id == ch.id, onClick = { state.toggleChild(ch) })
                }
            }
        }
        ThemePrimaryButton({ onConfirm(state.parent, state.child) }, stringResource(R.string.btn_confirm),
            Modifier.fillMaxWidth().testTag(CategorySelectorTags.OK))
    }
}
