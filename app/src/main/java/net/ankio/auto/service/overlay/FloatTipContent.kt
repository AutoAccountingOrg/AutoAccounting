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
package net.ankio.auto.service.overlay

import net.ankio.theme.compat.ThemeCircularProgressIndicator
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextAlign
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.StatusTag
import androidx.compose.ui.res.stringResource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.ankio.auto.http.api.BookNameAPI
import net.ankio.auto.ui.screen.common.AssetIconByName
import net.ankio.auto.ui.screen.common.CategoryIconByName
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.db.model.BillInfoModel
import java.util.Locale

/** 浮窗位置（PrefManager.floatGravityPosition） */
enum class TipPosition { LEFT, RIGHT, TOP;
    companion object {
        fun of(pref: String) = when (pref) { "right" -> RIGHT; "top" -> TOP; else -> LEFT }
    }
}

/** 浮窗展示数据（纯映射，便于测试） */
data class FloatTipModel(
    val money: String,
    val colorRes: Int,
    val category: String,
    val cateName: String,
    val remark: String,
    val asset: String?,
    val bookName: String,
    val type: String,
)

fun floatTipModel(bill: BillInfoModel, position: TipPosition, colorRes: Int, showAsset: Boolean) = FloatTipModel(
    money = String.format(Locale.getDefault(), if (position == TipPosition.TOP) "¥%.2f" else "%.2f", bill.money),
    colorRes = colorRes,
    category = bill.cateName.ifEmpty { "未分类" },
    cateName = bill.cateName,
    remark = bill.remark,
    asset = bill.accountNameFrom.takeIf { showAsset && it.isNotEmpty() },
    bookName = bill.bookName,
    type = bill.type.name,
)

/** 浮窗可变状态：内容 + 倒计时（剩余比例 / 秒） */
class FloatTipState(model: FloatTipModel, val position: TipPosition, totalSeconds: Int) {
    var model by mutableStateOf(model)
    var fraction by mutableFloatStateOf(1f)
    var secondsLeft by mutableIntStateOf(totalSeconds)
}

object FloatTipTags {
    const val ROOT = "float_tip_root"
    const val MONEY = "float_tip_money"
    const val TIME = "float_tip_time"
    const val REMARK = "float_tip_remark"
    const val ASSET = "float_tip_asset"
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FloatTipContent(state: FloatTipState, onClick: () -> Unit, onLongClick: () -> Unit) {
    val click = Modifier.testTag(FloatTipTags.ROOT).combinedClickable(onClick = onClick, onLongClick = onLongClick)
    if (state.position == TipPosition.TOP) TopTip(state, click) else SideTip(state, click)
}

/** 左/右贴边胶囊：分类图标外圈为倒计时红线环，金额按收支类型着色 */
@Composable
private fun SideTip(state: FloatTipState, modifier: Modifier) {
    val c = AnkioTheme.colorScheme
    val m = state.model
    val left = state.position == TipPosition.LEFT
    val shape = if (left) RoundedCornerShape(topEnd = 150.dp, bottomEnd = 150.dp)
    else RoundedCornerShape(topStart = 150.dp, bottomStart = 150.dp)
    val color = colorResource(m.colorRes)
    Row(
        modifier.height(60.dp).clip(shape).background(c.surfaceContainerHighest)
            .padding(start = if (left) 16.dp else 12.dp, end = if (left) 12.dp else 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val money: @Composable () -> Unit = {
            ThemeText(m.money, AnkioTheme.textStyles.body1.copy(fontSize = 18.sp), color, Modifier.testTag(FloatTipTags.MONEY))
        }
        if (left) { money(); Spacer(Modifier.width(12.dp)) }
        Box(Modifier.size(48.dp), contentAlignment = Alignment.Center) {
            ThemeCircularProgressIndicator(
                Modifier.fillMaxSize(), progress = state.fraction,
                color = c.primary, trackColor = Color.Transparent, strokeWidth = 3.dp,
            )
            Box(Modifier.size(36.dp).clip(CircleShape).background(c.surfaceContainer).padding(6.dp)) {
                TintedCategory(m, color)
            }
        }
        if (!left) { Spacer(Modifier.width(12.dp)); money() }
    }
}

/** 顶部浮窗（设计稿紧凑卡片）：头像 + 分类/账本 + 倒计时；居中金额；分类/账户/备注三行；底部倒计时细条。点击打开完整编辑面板 */
@Composable
private fun TopTip(state: FloatTipState, modifier: Modifier) {
    val d = AnkioTheme.design
    val m = state.model
    // 卡片 Surface 会拦截触摸，点击区域放在内部
    ThemeCard(
        Modifier.fillMaxWidth().padding(12.dp),
        shape = RoundedCornerShape(d.dimens.cardRadius),
        containerColor = d.colors.card,
    ) {
        Column(modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(d.dimens.rowAvatar).clip(RoundedCornerShape(d.dimens.rowAvatarRadius)).background(d.colors.accentSoft).padding(8.dp)) {
                    TintedCategory(m, d.colors.accent)
                }
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    ThemeText(m.category, d.type.rowTitle, d.colors.text, maxLines = 1)
                    if (m.bookName.isNotEmpty()) ThemeText(m.bookName, d.type.rowSub, d.colors.muted, maxLines = 1)
                }
                StatusTag("${state.secondsLeft}s", d.colors.warning, d.colors.warningSoft, Modifier.testTag(FloatTipTags.TIME))
            }
            ThemeText(
                m.money, d.type.sheetAmount.copy(fontSize = 30.sp, lineHeight = 36.sp), colorResource(m.colorRes),
                Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag(FloatTipTags.MONEY),
            )
            TipRow(stringResource(R.string.be_label_category), m.category)
            m.asset?.let { asset ->
                Row(Modifier.fillMaxWidth().padding(vertical = 5.dp).testTag(FloatTipTags.ASSET), verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(stringResource(R.string.be_label_account), d.type.rowSub, d.colors.muted, Modifier.weight(1f))
                    AssetIconByName(asset, Modifier.size(16.dp).clip(CircleShape))
                    Spacer(Modifier.width(4.dp))
                    ThemeText(asset, d.type.rowSub, d.colors.text)
                }
            }
            if (m.remark.isNotEmpty()) TipRow(stringResource(R.string.float_remark), m.remark, Modifier.testTag(FloatTipTags.REMARK))
            Spacer(Modifier.height(10.dp))
        }
        // 倒计时细条
        Box(Modifier.fillMaxWidth().height(3.dp).background(d.colors.line)) {
            Box(Modifier.fillMaxWidth(state.fraction).height(3.dp).background(d.colors.accent))
        }
    }
}

@Composable
private fun TipRow(label: String, value: String, modifier: Modifier = Modifier) {
    val d = AnkioTheme.design
    Row(modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        ThemeText(label, d.type.rowSub, d.colors.muted, Modifier.weight(1f))
        ThemeText(value, d.type.rowSub, d.colors.text, maxLines = 1)
    }
}

/** 分类图标统一着色（与旧版 ImageView tint 一致）；账本 id 异步解析 */
@Composable
private fun TintedCategory(m: FloatTipModel, tint: Color) {
    val bookId by produceState("", m.bookName, m.cateName) {
        if (m.cateName.isNotEmpty()) value = runCatching { BookNameAPI.getBook(m.bookName).remoteId }.getOrDefault("")
    }
    CategoryIconByName(m.cateName, Modifier.fillMaxSize(), bookId, m.type, tint)
}
