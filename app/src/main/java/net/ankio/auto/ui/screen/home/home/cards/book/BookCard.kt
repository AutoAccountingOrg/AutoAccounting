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

package net.ankio.auto.ui.screen.home.home.cards.book

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.Chevron
import net.ankio.auto.ui.screen.common.DesignCard
import net.ankio.auto.ui.screen.common.DesignRow
import net.ankio.auto.ui.screen.common.IconTile
import net.ankio.auto.ui.screen.common.QuickGrid
import net.ankio.auto.ui.screen.common.QuickItem
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeIcon

/** 首页快捷入口（数据 / 规则 在前，对应原底部导航） */
enum class HomeAction(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    DATA(R.drawable.ic_article, R.string.home_quick_data),
    RULES(R.drawable.setting2_icon_rule, R.string.title_rule),
    BOOKS(R.drawable.ic_book, R.string.title_books),
    CATEGORY(R.drawable.ic_category, R.string.title_category),
    CATEGORY_MAP(R.drawable.ic_swap_horiz, R.string.title_category_mapping),
    ASSETS(R.drawable.ic_account_balance_wallet, R.string.title_assets),
    ASSET_MAP(R.drawable.ic_compare_arrows, R.string.title_assets_map),
    TAG(R.drawable.ic_label, R.string.title_tag),
    WHITELIST(R.drawable.home_app_book, R.string.title_app_whitelist),
    DATA_FILTER(R.drawable.data_filter, R.string.title_data_filter),
}

/** 按功能开关生成入口 */
fun homeActions(multiBook: Boolean, assetManage: Boolean, tag: Boolean): List<HomeAction> = buildList {
    add(HomeAction.DATA); add(HomeAction.RULES)
    if (multiBook) add(HomeAction.BOOKS)
    add(HomeAction.CATEGORY); add(HomeAction.CATEGORY_MAP)
    if (assetManage) { add(HomeAction.ASSETS); add(HomeAction.ASSET_MAP) }
    if (tag) add(HomeAction.TAG)
    add(HomeAction.WHITELIST); add(HomeAction.DATA_FILTER)
}

object BookCardTags {
    const val APP = "bookCard:app"
    const val SYNC = "bookCard:sync"
    fun action(a: HomeAction) = "bookCard:action:${a.name}"
}

/** 快捷入口宫格（设计稿 4 列，44dp 强调色底块图标） */
@Composable
fun HomeQuickGrid(actions: List<HomeAction>, onAction: (HomeAction) -> Unit) {
    QuickGrid(actions.map { a -> QuickItem(a.icon, stringResource(a.label), BookCardTags.action(a)) { onAction(a) } })
}

/** 记账软件行：应用图标 + 名称/包名，右侧同步资产 */
@Composable
fun BookAppCard(
    appName: String,
    packageName: String,
    appIcon: ImageBitmap?,
    showSync: Boolean,
    onAppClick: () -> Unit,
    onSync: () -> Unit,
) {
    val d = AnkioTheme.design
    DesignCard {
        DesignRow(
            title = appName,
            subtitle = packageName,
            modifier = Modifier.testTag(BookCardTags.APP),
            leading = {
                if (appIcon != null) Image(appIcon, null, Modifier.size(d.dimens.rowAvatar).clip(RoundedCornerShape(d.dimens.rowAvatarRadius)))
                else IconTile(R.drawable.home_app_book, d.dimens.rowAvatar, d.dimens.rowAvatarRadius)
            },
            trailing = {
                if (showSync) ThemeIconButton(onClick = onSync, modifier = Modifier.testTag(BookCardTags.SYNC)) {
                    ThemeIcon(R.drawable.ic_sync, stringResource(R.string.action_sync), tint = d.colors.accent)
                } else Chevron()
            },
            onClick = onAppClick,
        )
    }
}

/** 兼容旧调用：记账软件行 + 快捷入口宫格 */
@Composable
fun BookCard(
    appName: String,
    packageName: String,
    appIcon: ImageBitmap?,
    showSync: Boolean,
    actions: List<HomeAction>,
    onAppClick: () -> Unit,
    onSync: () -> Unit,
    onAction: (HomeAction) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        HomeQuickGrid(actions, onAction)
        BookAppCard(appName, packageName, appIcon, showSync, onAppClick, onSync)
    }
}
