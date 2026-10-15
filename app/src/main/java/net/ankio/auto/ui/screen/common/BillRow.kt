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

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.utils.BillTool
import net.ankio.auto.utils.DateUtils
import net.ankio.auto.utils.PrefManager
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemeText
import org.ezbook.server.constant.BillState
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel

/** 账单行展示所需的偏好（便于测试） */
data class BillRowPrefs(
    val assetManage: Boolean = PrefManager.featureAssetManage,
    val baseCurrency: String = PrefManager.baseCurrency,
    val flagNotCount: Boolean = PrefManager.billFlagNotCount,
    val flagNotBudget: Boolean = PrefManager.billFlagNotBudget,
    val showMore: Boolean = PrefManager.autoGroup,
    val multiCurrency: Boolean = PrefManager.featureMultiCurrency,
    val expenseRed: Boolean = PrefManager.isExpenseRed,
)

/** 账单行的纯展示数据，替代 BillItemAdapter.onBindViewHolder 中的分支 */
data class BillRowData(
    val category: String,
    /** 非空时按名称加载分类图标 */
    val categoryIconName: String?,
    val fromAccount: String?,
    val toAccount: String?,
    val sign: String,
    val amount: String,
    val currencySuffix: String,
    val colorType: BillType,
    val time: String,
    val book: String?,
    /** <0 手续费，>0 优惠 */
    val fee: Double,
    val flagNotCount: Boolean,
    val flagNotBudget: Boolean,
    val tags: List<String>,
    val conversion: String?,
)

fun billRowData(
    bill: BillInfoModel,
    prefs: BillRowPrefs,
    defaultBookName: String,
    time: String,
    str: (Int, Array<out Any>) -> String,
): BillRowData {
    fun s(id: Int, vararg a: Any) = str(id, a)
    val transfer = bill.type in setOf(BillType.ExpendLending, BillType.ExpendRepayment, BillType.IncomeLending, BillType.IncomeRepayment, BillType.Transfer)
    val (category, icon) = when (bill.type) {
        BillType.Expend, BillType.Income -> bill.cateName to bill.cateName
        BillType.ExpendReimbursement, BillType.IncomeReimbursement -> s(R.string.income_reimbursement_info, bill.cateName) to bill.cateName
        BillType.IncomeRefund -> s(R.string.income_refund_info, bill.cateName) to null
        BillType.ExpendLending -> s(R.string.expend_lending) to null
        BillType.ExpendRepayment -> s(R.string.expend_repayment_info) to null
        BillType.IncomeLending -> s(R.string.income_lending) to null
        BillType.IncomeRepayment -> s(R.string.income_repayment_info) to null
        BillType.Transfer -> s(R.string.float_transfer) to null
    }
    val t = BillTool.getType(bill.type)
    val sign = when (t) { BillType.Expend -> "- "; BillType.Income -> "+ "; else -> "" }
    val cur = bill.currencyCode().takeIf { it != prefs.baseCurrency }
    return BillRowData(
        category = category,
        categoryIconName = icon,
        fromAccount = bill.accountNameFrom.takeIf { prefs.assetManage },
        toAccount = bill.accountNameTo.takeIf { prefs.assetManage && transfer },
        sign = sign,
        amount = bill.money.toString(),
        currencySuffix = if (cur.isNullOrEmpty()) "" else " $cur",
        colorType = t,
        time = time,
        book = bill.bookName.takeIf { it.isNotEmpty() && it != defaultBookName },
        fee = bill.fee,
        flagNotCount = prefs.flagNotCount && bill.hasFlag(BillInfoModel.FLAG_NOT_COUNT),
        flagNotBudget = prefs.flagNotBudget && bill.hasFlag(BillInfoModel.FLAG_NOT_BUDGET),
        tags = bill.getTagList(),
        conversion = if (!prefs.multiCurrency) null else bill.currencyModel().let { m ->
            if (m.code == prefs.baseCurrency || m.code.isEmpty() || m.rate <= 0) null
            else "≈ ${BillTool.formatAmount(bill.money * m.rate)} ${prefs.baseCurrency}"
        },
    )
}

object BillRowTags {
    fun row(id: Long) = "bill_row_$id"
    fun more(id: Long) = "bill_more_$id"
}

/** 与 BillTool.getColor 一致，但不直接读偏好 */
fun billColorRes(t: BillType, expenseRed: Boolean): Int = when (t) {
    BillType.Expend -> if (expenseRed) R.color.danger else R.color.success
    BillType.Income -> if (expenseRed) R.color.success else R.color.danger
    BillType.Transfer -> R.color.info
    else -> R.color.danger
}

@Composable
private fun Label(text: String, bg: Color, fg: Color) {
    ThemeText(text, AnkioTheme.design.type.caption, fg,
        Modifier.clip(RoundedCornerShape(6.dp)).background(bg).padding(horizontal = 6.dp, vertical = 1.dp))
}

/**
 * 账单行（设计稿）：左侧 38dp 分类头像，标题为分类，副行为 账户 · 时间；右侧金额（按收支着色）。
 * 手续费 / 优惠 / 标签 / 不计收支 等附加信息以小标签行展示；[container] 为 true 时自带卡片。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BillRow(
    bill: BillInfoModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: (() -> Unit)?,
    prefs: BillRowPrefs = BillRowPrefs(),
    container: Boolean = true,
) {
    if (container) DesignCard { BillRowContent(bill, onClick, onLongClick, onMore, prefs) }
    else BillRowContent(bill, onClick, onLongClick, onMore, prefs)
}

@OptIn(ExperimentalFoundationApi::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun BillRowContent(
    bill: BillInfoModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: (() -> Unit)?,
    prefs: BillRowPrefs,
) {
    val ctx = LocalContext.current
    val c = AnkioTheme.colorScheme
    val ds = AnkioTheme.design
    val d = billRowData(bill, prefs, stringResource(R.string.setting_default_book),
        DateUtils.stampToDate(bill.time, "HH:mm")) { id, a -> ctx.getString(id, *a) }
    Row(
        Modifier.fillMaxWidth().testTag(BillRowTags.row(bill.id))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(horizontal = ds.dimens.cardPadding, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(ds.dimens.rowAvatar).clip(RoundedCornerShape(ds.dimens.rowAvatarRadius)).background(ds.colors.accentSoft),
            contentAlignment = Alignment.Center,
        ) {
            if (d.categoryIconName != null) CategoryIconByName(d.categoryIconName, Modifier.size(22.dp))
            else ThemeText(d.category.take(1), ds.type.rowTitle, ds.colors.accent)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            ThemeText(d.category, ds.type.rowTitle, ds.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            val sub = buildList {
                d.fromAccount?.let { add(if (d.toAccount != null) "$it → ${d.toAccount}" else it) }
                add(d.time)
                if (bill.remark.isNotEmpty()) add(bill.remark)
            }.joinToString(" · ")
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (bill.auto) { ThemeIcon(Icons.Filled.Bolt, null, tint = ds.colors.accent, modifier = Modifier.size(12.dp)); Spacer(Modifier.width(2.dp)) }
                ThemeText(sub, ds.type.rowSub, ds.colors.muted, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                Spacer(Modifier.width(4.dp))
                ThemeIcon(
                    when (bill.state) { BillState.Synced -> R.drawable.ic_sync; BillState.Wait2Edit -> R.drawable.icon_edit; else -> R.drawable.ic_no_sync },
                    null, tint = ds.colors.muted, modifier = Modifier.size(12.dp),
                )
            }
            val hasTags = d.book != null || d.fee != 0.0 || d.flagNotCount || d.flagNotBudget || d.tags.isNotEmpty() || d.conversion != null
            if (hasTags) FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                d.conversion?.let { Label(it, ds.colors.bg, ds.colors.muted) }
                d.book?.let { Label(it, ds.colors.accentSoft, ds.colors.accent) }
                if (d.fee < 0) Label(stringResource(R.string.bill_fee_label, BillTool.formatAmount(kotlin.math.abs(d.fee))), ds.colors.dangerSoft, ds.colors.danger)
                if (d.fee > 0) Label(stringResource(R.string.bill_discount_label, BillTool.formatAmount(d.fee)), ds.colors.successSoft, ds.colors.success)
                if (d.flagNotCount) Label(stringResource(R.string.bill_flag_not_count), ds.colors.bg, ds.colors.muted)
                if (d.flagNotBudget) Label(stringResource(R.string.bill_flag_not_budget), ds.colors.bg, ds.colors.muted)
                d.tags.forEach { Label(it, ds.colors.accentSoft, ds.colors.accent) }
            }
        }
        Spacer(Modifier.width(8.dp))
        Column(horizontalAlignment = Alignment.End) {
            ThemeText(
                stringResource(R.string.bill_amount_format, d.sign.trim(), d.amount, d.currencySuffix), ds.type.amount,
                if (d.colorType == BillType.Expend && !prefs.expenseRed) ds.colors.text else colorResource(billColorRes(d.colorType, prefs.expenseRed)),
                maxLines = 1,
            )
            if (onMore != null && prefs.showMore) ThemeIconButton(onClick = onMore, modifier = Modifier.size(28.dp).testTag(BillRowTags.more(bill.id))) {
                ThemeIcon(Icons.Filled.MoreHoriz, stringResource(R.string.a11y_more), tint = c.onSurfaceVariant)
            }
        }
    }
}
