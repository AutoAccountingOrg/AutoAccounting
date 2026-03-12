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

package net.ankio.auto.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeSurface
import net.ankio.theme.compat.ThemeText
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewParameter
import net.ankio.auto.R
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider

/**
 * 卡片在分组中的位置，决定圆角方向。
 *
 * 与原版 View 体系的 [ExpandableCardGroup] 对齐：
 * 首张卡片顶部圆角、末张底部圆角、中间无圆角、独立卡片四角全圆。
 */
enum class CardPosition { FIRST, MIDDLE, LAST, ONLY }

/** 根据索引和总数计算卡片在组中的位置 */
fun cardPosition(index: Int, total: Int): CardPosition = when {
    total == 1 -> CardPosition.ONLY
    index == 0 -> CardPosition.FIRST
    index == total - 1 -> CardPosition.LAST
    else -> CardPosition.MIDDLE
}

/** 与原版 ExpandableCardGroup 的 24dp 圆角保持一致 */
fun groupedShape(position: CardPosition): RoundedCornerShape {
    val corner = 24.dp
    val zero = 0.dp
    return when (position) {
        CardPosition.ONLY -> RoundedCornerShape(corner)
        CardPosition.FIRST -> RoundedCornerShape(corner, corner, zero, zero)
        CardPosition.LAST -> RoundedCornerShape(zero, zero, corner, corner)
        CardPosition.MIDDLE -> RoundedCornerShape(zero)
    }
}

/**
 * Compose 版可展开手风琴卡片，还原原版 [ExpandableCardView] 交互。
 *
 * 布局：左侧图标(24dp, primary tint) → 右侧 header + detail。
 * - 收起：仅显示 header（标题 + headerTrailing），背景 SurfaceContainer
 * - 展开：追加 detail 内容，背景 PrimaryContainer，带垂直展开动画
 *
 * @param iconVector     左侧图标（Compose 图标库 ImageVector），当 iconContent 为 null 时使用
 * @param title          标题文字
 * @param expanded       是否展开
 * @param position       在卡片组中的位置（决定圆角）
 * @param onClick        点击回调（由调用方决定展开/触发动作的逻辑）
 * @param iconContent    自定义图标内容，非 null 时替代 iconVector（用于 App 图标等）
 * @param headerTrailing header 行尾部的额外内容（如状态图标），默认无
 * @param expandedContent 展开后显示的内容
 */
@Composable
fun ExpandableCard(
    iconVector: ImageVector,
    title: String,
    expanded: Boolean,
    position: CardPosition,
    onClick: () -> Unit,
    iconContent: @Composable (() -> Unit)? = null,
    headerTrailing: @Composable (() -> Unit)? = null,
    expandedContent: @Composable () -> Unit
) {
    val colors = AnkioTheme.colorScheme
    /* 展开用 surfaceContainerHigh，收起用 surfaceContainer */
    val bgColor = if (expanded) colors.surfaceContainerHigh else colors.surfaceContainer
    val shape = groupedShape(position)

    ThemeSurface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onClick),
        shape = shape,
        color = bgColor,
        shadowElevation = if (expanded) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconContent != null) {
                iconContent()
            } else {
                ThemeIcon(
                    imageVector = iconVector,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp),
                    tint = colors.primary
                )
            }
            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                /* header 行：标题 + 可选尾部内容 */
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(
                        text = title,
                        style = AnkioTheme.textStyles.title3,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    if (headerTrailing != null) {
                        Spacer(Modifier.width(12.dp))
                        headerTrailing()
                    }
                }

                /* detail 区：展开时显示，带动画 */
                AnimatedVisibility(
                    visible = expanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    expandedContent()
                }
            }
        }
    }
}

/**
 * 手风琴卡片组的间距，与原版 ExpandableCardGroup 的 2dp gap 一致。
 *
 * 在 `forEachIndexed` 循环中使用：
 * ```
 * if (i < items.lastIndex) CardGroupSpacer()
 * ```
 */
@Composable
fun CardGroupSpacer() {
    Spacer(Modifier.height(2.dp))
}

/** ExpandableCard 预览：3 张手风琴卡片，支持 Light/Dark/Monet，避免 PrefManager 初始化 */
@PreviewAll
@Composable
private fun ExpandableCardGroupPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    val titles = listOf("Xposed Mode", "LSPatch Mode", "OCR Mode")
    var expanded by remember { mutableIntStateOf(0) }

    PreviewAllThemes(config) {
        Column(Modifier.padding(16.dp)) {
            titles.forEachIndexed { i, title ->
                ExpandableCard(
                    iconVector = Icons.Filled.Layers,
                    title = title,
                    expanded = expanded == i,
                    position = cardPosition(i, titles.size),
                    onClick = { expanded = i }
                ) {
                    ThemeText(
                        text = "Description for $title",
                        style = AnkioTheme.textStyles.body1,
                        color = AnkioTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                if (i < titles.lastIndex) CardGroupSpacer()
            }
        }
    }
}
