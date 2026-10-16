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

package net.ankio.auto.ui.screen.assetselect

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import net.ankio.auto.ui.screen.common.SelectRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.asset.arrangeAssets
import net.ankio.auto.ui.screen.asset.assetTypeName
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.UrlIcon
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeLinearProgressIndicator
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.AssetsType
import org.ezbook.server.db.model.AssetsModel

object AssetSelectorTags { const val TITLE = "assetsel_title"; fun row(id: Long) = "assetsel:$id" }

/** 资产选择器状态：加载后按类型过滤（空过滤 = 全部），排序与资产页一致 */
class AssetSelectorState(private val load: suspend () -> List<AssetsModel>) {
    var loading by mutableStateOf(true); private set
    var assets by mutableStateOf<List<AssetsModel>>(emptyList()); private set

    suspend fun refresh(filter: Collection<AssetsType>) {
        loading = true
        val all = runCatching { load() }.getOrDefault(emptyList())
        assets = arrangeAssets(all, null).filter { filter.isEmpty() || it.type in filter }
        loading = false
    }
}

@Composable
fun AssetSelectorList(state: AssetSelectorState, showCurrency: Boolean, title: String? = null, current: String? = null, onSelect: (AssetsModel) -> Unit) {
    if (title != null) net.ankio.auto.ui.screen.common.SheetTitle(title, Modifier.testTag(AssetSelectorTags.TITLE))
    if (state.loading) { ThemeLinearProgressIndicator(modifier = Modifier.fillMaxWidth()); return }
    if (state.assets.isEmpty()) { EmptyHint(); return }
    LazyColumn(Modifier.fillMaxWidth().heightIn(max = 520.dp)) {
        items(state.assets, key = { it.id }) { a ->
            SelectRow(
                a.name, Modifier.testTag(AssetSelectorTags.row(a.id)),
                subtitle = stringResource(assetTypeName(a.type)),
                selected = a.name == current,
                divider = a != state.assets.last(),
                leading = { UrlIcon(a.icon, R.drawable.default_asset, Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))) },
                trailing = if (showCurrency) { { ThemeText(a.currency.name, AnkioTheme.design.type.rowSub, AnkioTheme.design.colors.accent) } } else null,
                onClick = { onSelect(a) },
            )
        }
    }
}
