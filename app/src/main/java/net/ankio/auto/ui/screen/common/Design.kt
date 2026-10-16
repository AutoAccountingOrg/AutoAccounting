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

import androidx.annotation.DrawableRes
import androidx.compose.material.icons.filled.Check
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeText

/*
 * 设计稿基础组件：页面大标题、分区标签、卡片、图标底块、状态点、胶囊标签。
 * 只依赖 theme 的设计令牌（AnkioTheme.design），Miuix / Material 两套引擎共用。
 */

object DesignTags {
    const val PAGE_TITLE = "design:pageTitle"
    fun sectionAction(title: String) = "design:sectionAction:$title"
}

/** 页面大标题（30sp 粗体）+ 可选副标题，右侧放图标按钮 */
@Composable
fun PageHeader(
    title: String,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    val d = AnkioTheme.design
    Row(
        Modifier.fillMaxWidth().padding(start = d.dimens.pageMargin + 4.dp, end = 8.dp, top = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            ThemeText(title, d.type.pageTitle, d.colors.text, modifier = Modifier.testTag(DesignTags.PAGE_TITLE), maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrEmpty()) ThemeText(subtitle, d.type.pageSubtitle, d.colors.muted)
        }
        actions()
    }
}

/** 分区标签（13sp 次要色）+ 右侧可选强调色文字操作 */
@Composable
fun SectionLabel(title: String, action: String? = null, onAction: (() -> Unit)? = null) {
    val d = AnkioTheme.design
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        ThemeText(title, d.type.sectionLabel, d.colors.muted, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            ThemeText(
                action, d.type.sectionLabel, d.colors.accent,
                modifier = Modifier.clip(RoundedCornerShape(6.dp)).testTag(DesignTags.sectionAction(title))
                    .clickable(onClick = onAction).padding(horizontal = 4.dp, vertical = 2.dp),
            )
        }
    }
}

/** 设计稿卡片：20dp 圆角、卡片色 */
@Composable
fun DesignCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val d = AnkioTheme.design
    ThemeCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(d.dimens.cardRadius),
        containerColor = d.colors.card,
        contentColor = d.colors.text,
        onClick = onClick,
        content = content,
    )
}

/** 强调色 12% 底块中的图标（快捷入口 44dp / 列表头像 38dp / 空状态 56dp） */
@Composable
fun IconTile(
    @DrawableRes icon: Int,
    size: Dp = AnkioTheme.design.dimens.quickIcon,
    radius: Dp = AnkioTheme.design.dimens.quickIconRadius,
    tint: Color = AnkioTheme.design.colors.accent,
    background: Color = AnkioTheme.design.colors.accentSoft,
) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(background), contentAlignment = Alignment.Center) {
        ThemeIcon(icon, null, Modifier.size(size * 0.48f), tint = tint)
    }
}

@Composable
fun IconTile(
    icon: ImageVector,
    size: Dp = AnkioTheme.design.dimens.quickIcon,
    radius: Dp = AnkioTheme.design.dimens.quickIconRadius,
    tint: Color = AnkioTheme.design.colors.accent,
    background: Color = AnkioTheme.design.colors.accentSoft,
) {
    Box(Modifier.size(size).clip(RoundedCornerShape(radius)).background(background), contentAlignment = Alignment.Center) {
        ThemeIcon(icon, null, Modifier.size(size * 0.48f), tint = tint)
    }
}

/** 状态点：8dp 实心 + 18dp 光晕 */
@Composable
fun StatusDot(color: Color, modifier: Modifier = Modifier) {
    Box(modifier.size(18.dp).clip(CircleShape).background(color.copy(alpha = 0.18f)), contentAlignment = Alignment.Center) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
    }
}

/** 胶囊标签（已识别 / 未匹配 等状态） */
@Composable
fun StatusTag(text: String, color: Color, background: Color, modifier: Modifier = Modifier) {
    ThemeText(
        text, AnkioTheme.design.type.caption, color,
        modifier = modifier.clip(RoundedCornerShape(99.dp)).background(background).padding(horizontal = 8.dp, vertical = 3.dp),
        maxLines = 1,
    )
}

/** 宫格快捷入口项 */
data class QuickItem(@param:DrawableRes val icon: Int, val label: String, val tag: String, val onClick: () -> Unit)

/** 4 列宫格（卡片内），图标 44dp/14dp 圆角 */
@Composable
fun QuickGrid(items: List<QuickItem>, columns: Int = 4) {
    val d = AnkioTheme.design
    DesignCard {
        Column(Modifier.padding(vertical = 10.dp, horizontal = 6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            items.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { item ->
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).testTag(item.tag)
                                .clickable(onClick = item.onClick).padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            IconTile(item.icon)
                            Spacer(Modifier.height(6.dp))
                            ThemeText(item.label, d.type.rowSub, d.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

/** 卡片内的列表行：左侧图标/头像、标题+副标题、右侧值与箭头 */
@Composable
fun DesignRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val d = AnkioTheme.design
    Row(
        modifier.fillMaxWidth().then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = d.dimens.cardPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null) { leading(); Spacer(Modifier.width(12.dp)) }
        Column(Modifier.weight(1f)) {
            ThemeText(title, d.type.rowTitle, d.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!subtitle.isNullOrEmpty()) ThemeText(subtitle, d.type.rowSub, d.colors.muted, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
    }
}

/** 行间分隔线（缩进到文字起点） */
@Composable
fun RowDivider(start: Dp = AnkioTheme.design.dimens.cardPadding) {
    Box(Modifier.fillMaxWidth().padding(start = start).height(0.5.dp).background(AnkioTheme.design.colors.line))
}

/** 右侧箭头 */
@Composable
fun Chevron() {
    ThemeIcon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(20.dp), tint = AnkioTheme.design.colors.muted)
}

/** 筛选胶囊（设计稿：选中为强调色底 + 白字，未选中为卡片底） */
@Composable
fun DesignChip(label: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    val d = AnkioTheme.design
    ThemeText(
        label, d.type.rowSub.copy(fontWeight = if (selected) androidx.compose.ui.text.font.FontWeight.SemiBold else null),
        if (selected) d.colors.onAccent else d.colors.text,
        Modifier.clip(RoundedCornerShape(99.dp)).background(if (selected) d.colors.accent else d.colors.card)
            .testTag(tag).semantics { this.selected = selected }.clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 6.dp),
        maxLines = 1,
    )
}

/** 分段控件：底色轨道 + 卡片色选中段（设计稿） */
@Composable
fun <T> Segmented(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    tag: (T) -> String,
    modifier: Modifier = Modifier,
) {
    val d = AnkioTheme.design
    Row(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(d.colors.bg).padding(3.dp)) {
        items.forEach { item ->
            val on = item == selected
            Box(
                Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(if (on) d.colors.card else Color.Transparent)
                    .testTag(tag(item)).semantics { this.selected = on }.clickable { onSelect(item) }.padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                ThemeText(label(item), d.type.rowSub.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal),
                    if (on) d.colors.text else d.colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}


/** 选择器 sheet 标题（设计稿：18sp 粗体，左对齐） */
@Composable
fun SheetTitle(text: String, modifier: Modifier = Modifier) {
    val d = AnkioTheme.design
    ThemeText(text, d.type.rowTitle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold), d.colors.text, modifier.fillMaxWidth().padding(bottom = 8.dp))
}

/** 选择器列表行：可选头像 + 标题/副标题 + 右侧内容 + 选中强调色对勾，行间细分隔线 */
@Composable
fun SelectRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    selected: Boolean = false,
    divider: Boolean = true,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val d = AnkioTheme.design
    Column(modifier.fillMaxWidth().semantics { this.selected = selected }.let { if (onClick != null) it.clickable(onClick = onClick) else it }) {
        Row(
            Modifier.fillMaxWidth().padding(vertical = 12.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            leading?.invoke()
            Column(Modifier.weight(1f)) {
                ThemeText(title, d.type.rowTitle, d.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (!subtitle.isNullOrEmpty()) ThemeText(subtitle, d.type.rowSub, d.colors.muted, maxLines = 1)
            }
            trailing?.invoke(this)
            if (selected) ThemeIcon(Icons.Filled.Check, null, Modifier.size(20.dp), tint = d.colors.accent)
        }
        if (divider) RowDivider(start = 4.dp)
    }
}
