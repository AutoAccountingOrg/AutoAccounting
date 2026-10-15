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

package net.ankio.auto.ui.screen.billeditor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import net.ankio.auto.ui.screen.common.Chevron
import net.ankio.auto.ui.screen.common.RowDivider
import net.ankio.auto.ui.screen.common.AssetIconByName
import net.ankio.auto.ui.screen.common.CategoryIconByName
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.auto.utils.BillTool
import net.ankio.auto.utils.DateUtils
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCheckbox
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemeIconButton
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel

object BillEditorTags {
    const val BOOK = "be:book"; const val MAIN_TYPES = "be:mainTypes"; const val AMOUNT = "be:amount"; const val FEE = "be:fee"
    const val NOT_COUNT = "be:notCount"; const val NOT_BUDGET = "be:notBudget"
    const val RULE_CLOSE = "be:ruleClose"; const val CATEGORY = "be:category"; const val TIME = "be:time"
    const val CURRENCY = "be:currency"; const val TAGS = "be:tags"; const val REMARK = "be:remark"
    const val ACCOUNT1 = "be:account1"; const val ACCOUNT2 = "be:account2"; const val SWAP = "be:swap"
    const val PERSON = "be:person"; const val BILLS = "be:bills"
    const val REMEMBER_CATEGORY = "be:rememberCategory"; const val REMEMBER_ASSET = "be:rememberAsset"
    const val CANCEL = "be:cancel"; const val SAVE = "be:save"
    fun main(t: BillType) = "be:main:${t.name}"
    fun sub(t: BillType) = "be:sub:${t.name}"
    fun suggestion(n: String) = "be:sug:$n"
}

/** 需要旧对话框或网络的操作，由宿主实现 */
interface BillEditorHost {
    fun pickBook()
    fun pickCategory()
    fun pickTime()
    fun pickTags()
    fun pickCurrency()
    fun pickAsset(first: Boolean)
    fun pickBills()
    fun disableRule()
    fun cancel()
    fun confirm()
}

fun billTypeLabel(t: BillType) = when (t) {
    BillType.Expend -> R.string.float_expend
    BillType.Income -> R.string.float_income
    BillType.Transfer -> R.string.float_transfer
    BillType.ExpendReimbursement -> R.string.expend_reimbursement
    BillType.IncomeReimbursement -> R.string.income_reimbursement
    BillType.ExpendLending -> R.string.lend
    BillType.IncomeLending -> R.string.borrow
    BillType.ExpendRepayment -> R.string.expend_repayment
    BillType.IncomeRepayment -> R.string.income_repayment
    BillType.IncomeRefund -> R.string.refund
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BillEditor(
    s: BillEditorState,
    host: BillEditorHost,
    /** 借贷对象候选（借出/还款给 borrowers，借入/收款 creditors，由宿主按类型给出） */
    personSuggestions: List<String> = emptyList(),
    currencyName: String = "",
    /** 外币换算提示（宿主用 BillTool.getConversionText 计算） */
    conversionText: String? = null,
    bookIcon: @Composable () -> Unit = {},
) {
    @Suppress("UNUSED_VARIABLE") val v = s.version
    val b: BillInfoModel = s.bill
    val f = s.features
    val c = AnkioTheme.colorScheme
    val t = AnkioTheme.textStyles
    val main = s.mainType
    val d = AnkioTheme.design
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(4.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // 设计稿：顶部居中「账本」+ 大号金额
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                Modifier.clip(RoundedCornerShape(99.dp)).testTag(BillEditorTags.BOOK).clickable(onClick = host::pickBook)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) { bookIcon(); Spacer(Modifier.width(6.dp)); ThemeText(b.bookName, d.type.rowSub, d.colors.muted) }
            AmountInput(s.amountText, s::onAmount, Modifier.testTag(BillEditorTags.AMOUNT))
            conversionText?.let { ThemeText(it, d.type.rowSub, d.colors.muted) }
        }
        // 设计稿：分段控件切换收支类型
        Segmented(
            BillEditorLogic.mainTypes(f), main, { s.setMainType(it) },
            label = { stringResource(billTypeLabel(it)) }, tag = { BillEditorTags.main(it) },
            modifier = Modifier.testTag(BillEditorTags.MAIN_TYPES),
        )
        if (BillEditorLogic.showFee(main, f)) ThemeTextField(s.feeText, s::onFee, Modifier.fillMaxWidth().testTag(BillEditorTags.FEE),
            label = stringResource(R.string.edit_fee), placeholder = stringResource(R.string.hint_fee),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        if (f.flagNotCount || f.flagNotBudget) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (f.flagNotCount) TagChip(stringResource(R.string.bill_flag_not_count), Modifier.testTag(BillEditorTags.NOT_COUNT),
                selected = b.hasFlag(BillInfoModel.FLAG_NOT_COUNT), onClick = { s.setFlag(BillInfoModel.FLAG_NOT_COUNT, !b.hasFlag(BillInfoModel.FLAG_NOT_COUNT)) })
            if (f.flagNotBudget) TagChip(stringResource(R.string.bill_flag_not_budget), Modifier.testTag(BillEditorTags.NOT_BUDGET),
                selected = b.hasFlag(BillInfoModel.FLAG_NOT_BUDGET), onClick = { s.setFlag(BillInfoModel.FLAG_NOT_BUDGET, !b.hasFlag(BillInfoModel.FLAG_NOT_BUDGET)) })
        }
        // 规则
        if (f.showRuleName && b.ruleName.isNotEmpty()) Row(verticalAlignment = Alignment.CenterVertically) {
            ThemeIcon(R.drawable.home_rule, null, tint = c.primary, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
            ThemeText(b.ruleName, t.body2, c.onSurfaceVariant, Modifier.weight(1f))
            if (!b.generateByAi() && !s.ruleDisabled) ThemeIconButton(onClick = host::disableRule, modifier = Modifier.testTag(BillEditorTags.RULE_CLOSE)) {
                ThemeIcon(R.drawable.ic_cancel, stringResource(R.string.disable_rule_title), tint = c.onSurfaceVariant)
            }
        }
        // 子类型
        val subs = BillEditorLogic.subTypes(main, f)
        if (subs.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            subs.forEach { st -> TagChip(stringResource(billTypeLabel(st)), Modifier.testTag(BillEditorTags.sub(st)), selected = b.type == st, onClick = { s.toggleSubType(st) }) }
        }
        // 设计稿：键值行（左标签、右取值 + 箭头），行间细线
        Column(Modifier.fillMaxWidth()) {
            if (main != BillType.Transfer) {
                Field(stringResource(R.string.be_label_category), BillEditorTags.CATEGORY, b.cateName, host::pickCategory) {
                    CategoryIconByName(b.cateName, Modifier.size(20.dp), type = main.name)
                }
                RowDivider(0.dp)
            }
            if (f.assetManage) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(stringResource(R.string.be_label_account), d.type.body, d.colors.muted, Modifier.width(64.dp))
                    Box(Modifier.weight(1f)) { Accounts(s, host, personSuggestions) }
                }
                RowDivider(0.dp)
            }
            Field(stringResource(R.string.be_label_time), BillEditorTags.TIME, DateUtils.stampToDate(b.time), host::pickTime) {}
            if (f.multiCurrency) {
                RowDivider(0.dp)
                Field(stringResource(R.string.be_label_currency), BillEditorTags.CURRENCY, currencyName.ifEmpty { b.currencyCode() }, host::pickCurrency) {}
            }
            if (BillEditorLogic.showTags(b.type, f)) {
                RowDivider(0.dp)
                val tags = b.getTagList()
                Row(Modifier.fillMaxWidth().testTag(BillEditorTags.TAGS).clickable(onClick = host::pickTags).padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    ThemeText(stringResource(R.string.be_label_tags), d.type.body, d.colors.muted, Modifier.width(64.dp))
                    FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                        if (tags.isEmpty()) TagChip(stringResource(R.string.bill_tag_unselected), onClick = host::pickTags)
                        else tags.forEach { TagChip(it, selected = true, onClick = host::pickTags) }
                    }
                    Chevron()
                }
            }
        }
        ThemeTextField(b.remark, { r -> s.edit { remark = r } }, Modifier.fillMaxWidth().testTag(BillEditorTags.REMARK), label = stringResource(R.string.float_remark))
        // 记住 + 按钮
        FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThemeCheckbox(s.rememberCategory, { s.rememberCategory = it }, Modifier.testTag(BillEditorTags.REMEMBER_CATEGORY))
                Spacer(Modifier.width(6.dp))
                ThemeText(stringResource(R.string.setting_auto_create_category), t.body2, c.onSurface)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ThemeCheckbox(s.rememberAsset, { s.rememberAsset = it }, Modifier.testTag(BillEditorTags.REMEMBER_ASSET))
                Spacer(Modifier.width(6.dp))
                ThemeText(stringResource(R.string.setting_auto_asset_mapping), t.body2, c.onSurface)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeSecondaryButton(host::cancel, stringResource(R.string.btn_cancel), Modifier.weight(1f).testTag(BillEditorTags.CANCEL))
            ThemePrimaryButton(host::confirm, stringResource(R.string.btn_save), Modifier.weight(1f).testTag(BillEditorTags.SAVE))
        }
    }
}

/** 键值行：左侧标签，右侧图标 + 取值 + 箭头 */
@Composable
private fun Field(label: String, tag: String, text: String, onClick: () -> Unit, icon: @Composable () -> Unit) {
    val d = AnkioTheme.design
    Row(Modifier.fillMaxWidth().testTag(tag).clickable(onClick = onClick).padding(vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        ThemeText(label, d.type.body, d.colors.muted, Modifier.width(64.dp))
        Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End), verticalAlignment = Alignment.CenterVertically) {
            icon()
            ThemeText(text.ifEmpty { "-" }, d.type.body.copy(fontWeight = FontWeight.Medium), d.colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Chevron()
    }
}

/** 大号金额输入（居中，¥ 前缀） */
@Composable
private fun AmountInput(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val d = AnkioTheme.design
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        ThemeText("¥", d.type.sheetAmount.copy(fontSize = 26.sp), d.colors.text)
        Spacer(Modifier.width(4.dp))
        BasicTextField(
            value, onChange, modifier.width(IntrinsicSize.Min).widthIn(min = 60.dp),
            textStyle = d.type.sheetAmount.copy(color = d.colors.text),
            singleLine = true,
            cursorBrush = SolidColor(d.colors.accent),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        )
    }
}

/** 分段控件：底色轨道 + 卡片色选中段（设计稿） */
@Composable
internal fun <T> Segmented(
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

@Composable
private fun AccountChip(name: String, tag: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.testTag(tag).clickable(onClick = onClick).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        AssetIconByName(name, Modifier.size(24.dp)); Spacer(Modifier.width(6.dp))
        ThemeText(name.ifEmpty { "-" }, AnkioTheme.textStyles.body1, AnkioTheme.colorScheme.onSurface)
    }
}

@Composable
private fun Accounts(s: BillEditorState, host: BillEditorHost, suggestions: List<String>) {
    // 强跳过模式下 s 实例不变会跳过重组，这里显式读取版本号订阅账单变化
    @Suppress("UNUSED_VARIABLE") val v = s.version
    val b = s.bill
    val c = AnkioTheme.colorScheme
    val swap: @Composable () -> Unit = {
        ThemeIconButton(onClick = s::swap, modifier = Modifier.testTag(BillEditorTags.SWAP)) {
            ThemeText(stringResource(R.string.transfer_direction_arrow), AnkioTheme.textStyles.body1, c.primary)
        }
    }
    @Composable fun person(value: String, set: (String) -> Unit, hint: Int, modifier: Modifier) = Column(modifier) {
        ThemeTextField(value, set, Modifier.fillMaxWidth().testTag(BillEditorTags.PERSON), label = stringResource(hint))
        val matches = suggestions.filter { it != value && (value.isEmpty() || it.contains(value)) }.take(6)
        if (matches.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            matches.forEach { m -> TagChip(m, Modifier.testTag(BillEditorTags.suggestion(m)), onClick = { set(m) }) }
        }
    }
    when (BillEditorLogic.accountLayout(b.type)) {
        AccountLayout.SINGLE -> AccountChip(b.accountNameFrom, BillEditorTags.ACCOUNT1, { host.pickAsset(true) })
        AccountLayout.SINGLE_WITH_BILLS -> Row(verticalAlignment = Alignment.CenterVertically) {
            AccountChip(b.accountNameFrom, BillEditorTags.ACCOUNT1, { host.pickAsset(true) }, Modifier.weight(1f))
            val n = BillEditorLogic.chosenBills(b).size
            TagChip(if (n == 0) stringResource(R.string.float_choose_bill) else pluralStringResource(R.plurals.float_choose_bills, n, n),
                Modifier.testTag(BillEditorTags.BILLS), onClick = host::pickBills)
        }
        AccountLayout.TRANSFER -> Row(verticalAlignment = Alignment.CenterVertically) {
            AccountChip(b.accountNameFrom, BillEditorTags.ACCOUNT1, { host.pickAsset(true) }, Modifier.weight(1f)); swap()
            AccountChip(b.accountNameTo, BillEditorTags.ACCOUNT2, { host.pickAsset(false) }, Modifier.weight(1f))
        }
        AccountLayout.ACCOUNT_TO_PERSON -> Row(verticalAlignment = Alignment.CenterVertically) {
            AccountChip(b.accountNameFrom, BillEditorTags.ACCOUNT1, { host.pickAsset(true) }, Modifier.weight(1f)); swap()
            person(b.accountNameTo, { v -> s.edit { accountNameTo = v } },
                if (b.type == BillType.ExpendLending) R.string.float_expend_debt else R.string.float_income_debt, Modifier.weight(1f))
        }
        AccountLayout.PERSON_TO_ACCOUNT -> Row(verticalAlignment = Alignment.CenterVertically) {
            person(b.accountNameFrom, { v -> s.edit { accountNameFrom = v } },
                if (b.type == BillType.IncomeLending) R.string.float_income_debt else R.string.float_expend_debt, Modifier.weight(1f)); swap()
            AccountChip(b.accountNameTo, BillEditorTags.ACCOUNT2, { host.pickAsset(false) }, Modifier.weight(1f))
        }
    }
}
