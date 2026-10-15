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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeText

/** 首页快捷入口 */
enum class HomeAction(@param:DrawableRes val icon: Int, @param:StringRes val label: Int) {
    BOOKS(R.drawable.ic_book, R.string.title_books),
    CATEGORY(R.drawable.ic_category, R.string.title_category),
    CATEGORY_MAP(R.drawable.ic_swap_horiz, R.string.title_category_mapping),
    ASSETS(R.drawable.ic_account_balance_wallet, R.string.title_assets),
    ASSET_MAP(R.drawable.ic_compare_arrows, R.string.title_assets_map),
    TAG(R.drawable.ic_label, R.string.title_tag),
    WHITELIST(R.drawable.home_app_book, R.string.title_app_whitelist),
    DATA_FILTER(R.drawable.data_filter, R.string.title_data_filter),
}

/** 按功能开关生成入口（顺序与旧网格一致） */
fun homeActions(multiBook: Boolean, assetManage: Boolean, tag: Boolean): List<HomeAction> = buildList {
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
    val colors = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    ThemeCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().testTag(BookCardTags.APP).clickable(onClick = onAppClick).padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (appIcon != null) Image(appIcon, null, Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)))
            else Box(Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(colors.surfaceContainerHigh))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                ThemeText(appName, text.body1, colors.onSurface)
                ThemeText(packageName, text.body2, colors.onSurfaceVariant)
            }
            if (showSync) ThemeIconButton(onClick = onSync, modifier = Modifier.testTag(BookCardTags.SYNC)) {
                ThemeIcon(Icons.Filled.Refresh, stringResource(R.string.action_sync), tint = colors.primary)
            }
        }
        actions.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                row.forEach { a ->
                    Column(
                        Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).testTag(BookCardTags.action(a))
                            .clickable { onAction(a) }.padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(Modifier.size(net.ankio.auto.ui.screen.home.home.cards.month.HOME_ICON_SIZE).clip(CircleShape).background(colors.secondaryContainer), contentAlignment = Alignment.Center) {
                            ThemeIcon(a.icon, null, tint = colors.onSecondaryContainer, modifier = Modifier.size(20.dp))
                        }
                        ThemeText(stringResource(a.label), text.body2, colors.onSurface)
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
        Spacer(Modifier.padding(bottom = 8.dp))
    }
}
