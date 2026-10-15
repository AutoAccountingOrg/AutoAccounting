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

package net.ankio.auto.ui.screen.common

import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField
import net.ankio.theme.compat.ThemeTopAppBar

object ListTags {
    const val EMPTY = "list_empty"
    const val SEARCH = "list_search"
}

object BackTopBarTags {
    const val BACK = "topbar:back"
    const val TITLE = "topbar:title"
}

/** 子页面顶栏（设计稿）：强调色返回箭头 + 左对齐粗体标题，右侧操作 */
@Composable
fun BackTopBar(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}) {
    val d = AnkioTheme.design
    androidx.compose.foundation.layout.Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp)
            .padding(start = if (onBack != null) 4.dp else d.dimens.pageMargin + 4.dp, end = 4.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
    ) {
        if (onBack != null) ThemeIconButton(onClick = onBack, modifier = Modifier.testTag(BackTopBarTags.BACK)) {
            ThemeIcon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(R.string.a11y_back), Modifier.size(30.dp), tint = d.colors.accent)
        }
        net.ankio.theme.compat.ThemeText(
            title, d.type.subPageTitle, d.colors.text,
            Modifier.weight(1f).testTag(BackTopBarTags.TITLE),
            maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
        )
        androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { actions() }
    }
}

@Composable
fun EmptyHint(
    modifier: Modifier = Modifier,
    title: String? = null,
    hint: String? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector = androidx.compose.material.icons.Icons.Outlined.Inbox,
    compact: Boolean = false,
) {
    // 统一委托给 EmptyState（保留 ListTags.EMPTY 标签）
    EmptyState(title ?: stringResource(R.string.empty_title_default), modifier, icon = icon, hint = hint, compact = compact)
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit) {
    ThemeTextField(
        value = value,
        onValueChange = onChange,
        placeholder = stringResource(R.string.item_search),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag(ListTags.SEARCH),
    )
}

/** 分页列表：空态 + 滚动到底自动加载更多 */
@Composable
fun <T> PagedLazyColumn(
    list: PagedList<T>,
    modifier: Modifier = Modifier,
    empty: (@Composable () -> Unit)? = null,
    content: LazyListScope.(List<T>) -> Unit,
) {
    if (list.loaded && list.items.isEmpty()) {
        if (empty != null) empty() else EmptyHint(modifier)
        return
    }
    val state = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = state.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= state.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, list.items.size) { if (nearEnd && list.loaded) list.loadMore() }
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = state,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) { content(list.items) }
}

/** 为 true 时 [ListPage] 以嵌入模式渲染（由外层页面提供标题） */
val LocalEmbeddedList = androidx.compose.runtime.staticCompositionLocalOf { false }

@Composable
fun ListPage(title: String, onBack: (() -> Unit)?, actions: @Composable () -> Unit = {}, body: @Composable () -> Unit) {
    if (LocalEmbeddedList.current) {
        // 嵌入（如映射页分段）时不显示标题栏，仅保留右侧操作
        Column(Modifier.fillMaxSize()) {
            androidx.compose.foundation.layout.Row(
                Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) { actions() }
            body()
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        // 无返回键（底部导航一级页）使用设计稿大标题，子页使用返回顶栏
        if (onBack == null) PageHeader(title) { actions() } else BackTopBar(title, onBack, actions)
        body()
    }
}
