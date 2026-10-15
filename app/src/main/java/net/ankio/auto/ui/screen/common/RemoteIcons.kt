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

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import net.ankio.auto.R
import net.ankio.auto.http.api.AssetsAPI
import net.ankio.auto.http.api.CategoryAPI

/** 按名称异步解析分类图标（与旧 ImageView.setCategoryIcon(name) 等价） */
@Composable
fun CategoryIconByName(name: String, modifier: Modifier = Modifier.size(32.dp), bookId: String = "", type: String = "", tint: Color? = null) {
    val icon by produceState<String?>(null, name, bookId, type) {
        val cate = if (name.contains("-")) name.split("-")[1].trim() else name
        value = if (cate.isEmpty()) null else runCatching { CategoryAPI.getByName(cate, bookId, type)?.icon }.getOrNull()
    }
    CategoryUrlIcon(icon, modifier, tint)
}

@Composable
fun AssetIconByName(name: String, modifier: Modifier = Modifier.size(32.dp)) {
    val icon by produceState<String?>(null, name) {
        value = runCatching { AssetsAPI.getByName(name)?.icon }.getOrNull()
    }
    UrlIcon(icon, R.drawable.default_asset, modifier)
}

@Composable
fun UrlIcon(url: String?, fallback: Int, modifier: Modifier = Modifier.size(32.dp), tint: Color? = null, fallbackTint: Color? = null) {
    val p = painterResource(fallback)
    // 未成功加载远程图（无 URL / 加载中 / 失败）时显示的是默认图，按 fallbackTint 着色
    var loaded by androidx.compose.runtime.remember(url) { androidx.compose.runtime.mutableStateOf(false) }
    val effective = tint ?: fallbackTint.takeIf { !loaded }
    AsyncImage(
        model = url?.ifBlank { null }, contentDescription = null, modifier = modifier,
        placeholder = p, error = p, fallback = p, colorFilter = effective?.let { ColorFilter.tint(it) },
        onSuccess = { loaded = true }, onError = { loaded = false },
    )
}

/** 分类图标：默认图标是白色字形，无 URL 时着色为 onSurfaceVariant，避免在浅色卡片上不可见 */
@Composable
fun CategoryUrlIcon(url: String?, modifier: Modifier = Modifier.size(32.dp), tint: Color? = null) =
    UrlIcon(url, R.drawable.default_cate, modifier, tint, fallbackTint = net.ankio.theme.AnkioTheme.colorScheme.onSurfaceVariant)
