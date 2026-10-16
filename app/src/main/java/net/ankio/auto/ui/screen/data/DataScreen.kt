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

package net.ankio.auto.ui.screen.data

import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.ConfirmSheet
import net.ankio.auto.ui.screen.common.DesignCard
import net.ankio.auto.ui.screen.common.DesignChip
import net.ankio.auto.ui.screen.common.StatusTag
import net.ankio.auto.ui.screen.common.FilterDropdown
import net.ankio.auto.ui.screen.common.EmptyHint
import net.ankio.auto.ui.screen.common.ListPage
import net.ankio.auto.ui.screen.common.PagedLazyColumn
import net.ankio.auto.ui.screen.common.SearchField
import net.ankio.auto.utils.DateUtils
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.DataType
import org.ezbook.server.db.model.AppDataModel

object DataTags {
    const val SEARCH = "data:search"
    const val CLEAR = "data:clear"
    fun row(id: Long) = "data:row:$id"
    fun content(id: Long) = "data:content:$id"
    fun test(id: Long) = "data:test:$id"
    fun create(id: Long) = "data:create:$id"
    fun upload(id: Long) = "data:upload:$id"
    fun status(id: Long) = "data:status:$id"
    fun preview(id: Long) = "data:preview:$id"
    fun raw(id: Long) = "data:raw:$id"
    fun chip(key: String) = "data:chip:$key"
}

/** 数据行上的操作 */
interface DataActions {
    fun test(item: AppDataModel)
    fun content(item: AppDataModel)
    fun image(item: AppDataModel)
    fun createRule(item: AppDataModel)
    fun upload(item: AppDataModel)
}

/** 应用名与图标的解析（宿主注入，测试时可返回 null） */
data class AppLabel(val name: String, val icon: ImageBitmap?)

@Composable
fun DataScreen(
    vm: DataViewModel,
    actions: DataActions,
    appLabel: (String) -> AppLabel? = { null },
    onBack: (() -> Unit)? = null,
) {
    val c = AnkioTheme.colorScheme
    ListPage(stringResource(R.string.title_data), onBack, actions = {
        ThemeIconButton(onClick = { if (vm.searching) vm.closeSearch() else vm.openSearch() }, modifier = Modifier.testTag(DataTags.SEARCH)) {
            if (vm.searching) ThemeIcon(Icons.Filled.Close, stringResource(R.string.close), tint = c.onSurface)
            else ThemeIcon(R.drawable.menu_icon_search, stringResource(R.string.item_search), tint = c.onSurface)
        }
        ThemeIconButton(onClick = vm::requestClear, modifier = Modifier.testTag(DataTags.CLEAR)) {
            ThemeIcon(R.drawable.menu_icon_clear, stringResource(R.string.item_clear), tint = c.onSurface)
        }
    }) {
        if (vm.searching) SearchField(vm.search, vm::onSearch)
        val typeLabels = stringArrayResource(R.array.rule_type_options)
        val d = AnkioTheme.design
        // 设计稿：胶囊筛选（全部 / 未识别 / 已识别 / 来源类型），应用筛选为末尾下拉
        Row(
            Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = d.dimens.pageMargin, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DesignChip(stringResource(R.string.data_filter_all), vm.match == null && vm.type == null, DataTags.chip("all")) {
                vm.filterMatch(null); vm.filterType(null)
            }
            DesignChip(stringResource(R.string.data_status_unmatched), vm.match == false, DataTags.chip("unmatched")) {
                vm.filterMatch(if (vm.match == false) null else false)
            }
            DesignChip(stringResource(R.string.data_status_matched), vm.match == true, DataTags.chip("matched")) {
                vm.filterMatch(if (vm.match == true) null else true)
            }
            listOf(DataType.NOTICE, DataType.DATA, DataType.OCR).forEachIndexed { i, t ->
                DesignChip(typeLabels[i + 1], vm.type == t, DataTags.chip(t.name)) { vm.filterType(if (vm.type == t) null else t) }
            }
            FilterDropdown(
                label = if (vm.app.isEmpty()) typeLabels[0] else vm.apps[vm.app] ?: vm.app,
                options = listOf(typeLabels[0] to "") + vm.apps.map { (pkg, name) -> name to pkg },
                onSelect = { _, v -> vm.filterApp(v) },
                onOpen = vm::loadApps,
            )
        }
        PagedLazyColumn(vm.list, empty = { EmptyHint(title = stringResource(R.string.empty_data_title), hint = stringResource(R.string.empty_data_hint)) }) { rows ->
            items(rows, key = { it.id }) { item -> DataRow(item, appLabel(item.app), actions, onLongClick = { vm.requestDelete(item) }) }
        }
    }
    vm.pendingDelete?.let {
        ConfirmSheet(stringResource(R.string.delete_title), stringResource(R.string.delete_data_message), vm::confirmDelete, vm::cancelDelete)
    }
    if (vm.confirmClear) {
        ConfirmSheet(stringResource(R.string.delete_data), stringResource(R.string.delete_msg), vm::clearAll, vm::cancelClear)
    }
}

/** 数据卡片预览：标题（短信发件人 / 通知标题）+ 正文；非 JSON 时按原文折叠空白 */
data class DataPreview(val title: String, val body: String)

fun dataPreview(raw: String): DataPreview {
    val obj = runCatching { com.google.gson.JsonParser.parseString(raw).takeIf { it.isJsonObject }?.asJsonObject }.getOrNull()
    fun str(vararg keys: String) = keys.firstNotNullOfOrNull { k ->
        obj?.get(k)?.takeIf { it.isJsonPrimitive }?.asString?.trim()?.takeIf { it.isNotEmpty() }
    }.orEmpty()
    val squash = { t: String -> t.replace(Regex("\\s+"), " ").trim() }
    if (obj == null) return DataPreview("", squash(raw))
    val body = str("body", "text", "content", "msg")
    return if (body.isEmpty()) DataPreview(str("sender", "title"), squash(raw)) else DataPreview(str("sender", "title"), squash(body))
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun DataRow(item: AppDataModel, label: AppLabel?, actions: DataActions, onLongClick: () -> Unit) {
    val d = AnkioTheme.design
    var expanded by androidx.compose.runtime.saveable.rememberSaveable(item.id) { androidx.compose.runtime.mutableStateOf(false) }
    val matched = item.isMatched()
    DesignCard {
        Column(Modifier.fillMaxWidth().testTag(DataTags.row(item.id)).combinedClickable(onClick = {}, onLongClick = onLongClick).padding(d.dimens.cardPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // 头部：应用头像（38dp/12dp 圆角）+ 名称，副行为时间 · 来源类型；右侧为识别状态胶囊
            Row(verticalAlignment = Alignment.CenterVertically) {
                val name = label?.name ?: item.app
                val icon = label?.icon
                if (icon != null) Image(icon, null, Modifier.size(d.dimens.rowAvatar).clip(RoundedCornerShape(d.dimens.rowAvatarRadius)))
                else LetterAvatar(name)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    ThemeText(name, d.type.rowTitle, d.colors.text, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    val type = stringResource(when (item.type) {
                        DataType.NOTICE -> R.string.data_type_notice
                        DataType.DATA -> R.string.data_type_app
                        DataType.OCR -> R.string.data_type_ocr
                    })
                    ThemeText("${DateUtils.stampToDate(item.time)} · $type", d.type.rowSub, d.colors.muted, maxLines = 1)
                }
                StatusChip(matched, Modifier.testTag(DataTags.status(item.id)))
            }
            if (item.image.isNotBlank()) {
                AsyncImage(item.image, null, Modifier.fillMaxWidth().heightIn(max = 160.dp).clip(RoundedCornerShape(12.dp))
                    .testTag(DataTags.content(item.id)).clickable { actions.image(item) }, contentScale = ContentScale.Fit)
            } else {
                val preview = remember(item.data) { dataPreview(item.data) }
                // 原文摘要：页面底色浅块
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(d.colors.bg)
                        .testTag(DataTags.content(item.id)).clickable { expanded = !expanded }.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    if (preview.title.isNotEmpty()) ThemeText(preview.title, d.type.rowSub, d.colors.muted, maxLines = 1)
                    ThemeText(
                        preview.body, d.type.body, d.colors.muted,
                        Modifier.testTag(DataTags.preview(item.id)),
                        maxLines = if (expanded) Int.MAX_VALUE else 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
            if (matched) ThemeText(extractRuleName(item.rule), d.type.rowSub, d.colors.accent, maxLines = 1)
            // 操作：右对齐文字按钮；未识别时主操作为「创建规则」，已识别时为「测试」
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
                if (item.image.isBlank()) ActionText(R.string.data_view_raw, DataTags.raw(item.id), primary = false) { actions.content(item) }
                ActionText(if (item.hasValidMatch()) R.string.btn_upload_feedback else R.string.btn_upload_adapter, DataTags.upload(item.id), primary = false) { actions.upload(item) }
                if (matched) {
                    ActionText(R.string.btn_create_rule, DataTags.create(item.id), primary = false) { actions.createRule(item) }
                    ActionText(R.string.btn_test_rule, DataTags.test(item.id), primary = true) { actions.test(item) }
                } else {
                    ActionText(R.string.btn_test_rule, DataTags.test(item.id), primary = false) { actions.test(item) }
                    ActionText(R.string.btn_create_rule, DataTags.create(item.id), primary = true) { actions.createRule(item) }
                }
            }
        }
    }
}

/** 无图标时的首字头像（强调色 12% 底块） */
@Composable
private fun LetterAvatar(name: String) {
    val d = AnkioTheme.design
    Box(
        Modifier.size(d.dimens.rowAvatar).clip(RoundedCornerShape(d.dimens.rowAvatarRadius)).background(d.colors.accentSoft),
        contentAlignment = Alignment.Center,
    ) { ThemeText(name.take(1), d.type.rowTitle, d.colors.accent) }
}

/** 识别状态胶囊：已识别为成功绿，未识别为警示橙（设计稿） */
@Composable
private fun StatusChip(matched: Boolean, modifier: Modifier = Modifier) {
    val d = AnkioTheme.design
    StatusTag(
        stringResource(if (matched) R.string.data_status_matched else R.string.data_status_unmatched),
        if (matched) d.colors.success else d.colors.warning,
        if (matched) d.colors.successSoft else d.colors.warningSoft,
        modifier,
    )
}

@Composable
private fun ActionText(res: Int, tag: String, primary: Boolean, onClick: () -> Unit) {
    val d = AnkioTheme.design
    ThemeText(
        stringResource(res),
        if (primary) d.type.rowSub.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold) else d.type.rowSub,
        if (primary) d.colors.accent else d.colors.muted,
        Modifier.clip(RoundedCornerShape(8.dp)).testTag(tag).clickable(onClick = onClick).padding(horizontal = 8.dp, vertical = 6.dp),
    )
}
