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
    ThemeText(text, AnkioTheme.textStyles.body2, fg,
        Modifier.clip(RoundedCornerShape(4.dp)).background(bg).padding(horizontal = 6.dp, vertical = 1.dp))
}

/** 账单卡片（点击编辑，长按删除，更多按钮查看合并账单） */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BillRow(
    bill: BillInfoModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: (() -> Unit)?,
    prefs: BillRowPrefs = BillRowPrefs(),
) {
    val ctx = LocalContext.current
    val c = AnkioTheme.colorScheme
    val text = AnkioTheme.textStyles
    val d = billRowData(bill, prefs, stringResource(R.string.setting_default_book),
        DateUtils.stampToDate(bill.time, "HH:mm:ss")) { id, a -> ctx.getString(id, *a) }
    ThemeCard(Modifier.fillMaxWidth()) {
        Column(
            Modifier.fillMaxWidth().testTag(BillRowTags.row(bill.id))
                .combinedClickable(onClick = onClick, onLongClick = onLongClick).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (d.categoryIconName != null) { CategoryIconByName(d.categoryIconName, Modifier.size(24.dp)); Spacer(Modifier.width(8.dp)) }
                ThemeText(d.category, text.body1, c.onSurface, Modifier.weight(1f))
                ThemeText(stringResource(R.string.bill_amount_format, d.sign, d.amount, d.currencySuffix), text.body1, colorResource(billColorRes(d.colorType, prefs.expenseRed)))
            }
            d.conversion?.let { ThemeText(it, text.body2, c.onSurfaceVariant) }
            if (bill.remark.isNotEmpty()) ThemeText(bill.remark, text.body2, c.onSurfaceVariant)
            if (d.fromAccount != null) Row(verticalAlignment = Alignment.CenterVertically) {
                AssetIconByName(d.fromAccount, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                ThemeText(d.fromAccount, text.body2, c.onSurfaceVariant)
                if (d.toAccount != null) {
                    ThemeIcon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = c.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp).size(14.dp))
                    AssetIconByName(d.toAccount, Modifier.size(18.dp)); Spacer(Modifier.width(4.dp))
                    ThemeText(d.toAccount, text.body2, c.onSurfaceVariant)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp),
                itemVerticalAlignment = Alignment.CenterVertically) {
                ThemeText(d.time, text.body2, c.onSurfaceVariant)
                d.book?.let { Label(it, c.secondaryContainer, c.onSecondaryContainer) }
                if (d.fee < 0) Label(stringResource(R.string.bill_fee_label, BillTool.formatAmount(kotlin.math.abs(d.fee))), c.errorContainer, c.onErrorContainer)
                if (d.fee > 0) Label(stringResource(R.string.bill_discount_label, BillTool.formatAmount(d.fee)), c.tertiaryContainer, c.onTertiaryContainer)
                if (d.flagNotCount) Label(stringResource(R.string.bill_flag_not_count), c.surfaceContainerHigh, c.onSurfaceVariant)
                if (d.flagNotBudget) Label(stringResource(R.string.bill_flag_not_budget), c.surfaceContainerHigh, c.onSurfaceVariant)
                d.tags.forEach { Label(it, c.primaryContainer, c.onPrimaryContainer) }
                if (bill.auto) ThemeIcon(Icons.Filled.Bolt, null, tint = c.primary, modifier = Modifier.size(14.dp))
                ThemeIcon(
                    when (bill.state) { BillState.Synced -> R.drawable.ic_sync; BillState.Wait2Edit -> R.drawable.icon_edit; else -> R.drawable.ic_no_sync },
                    null, tint = c.onSurfaceVariant, modifier = Modifier.size(14.dp),
                )
            }
            if (onMore != null && prefs.showMore) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                ThemeIconButton(onClick = onMore, modifier = Modifier.size(28.dp).testTag(BillRowTags.more(bill.id))) {
                    ThemeIcon(Icons.Filled.MoreHoriz, stringResource(R.string.a11y_more), tint = c.onSurfaceVariant)
                }
            }
        }
    }
}
