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

package net.ankio.auto.ui.screen.rule

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.ui.screen.common.BackTopBar
import net.ankio.auto.ui.screen.common.TagChip
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeCard
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.compat.ThemeTextField
import net.ankio.theme.sheet.ThemeBottomSheet

object CategoryRuleEditTags {
    const val SAVE = "cre:save"
    const val ADD = "cre:add"
    const val APPLY = "cre:apply"
    const val REMOVE = "cre:remove"
    const val FIELD1 = "cre:field1"
    const val FIELD2 = "cre:field2"
    const val REGEX = "cre:regex"
    const val INCOME = "cre:income"
    const val EXPEND = "cre:expend"
    fun kind(k: ConditionKind) = "cre:kind:${k.name}"
}

@Composable
fun CategoryRuleEditScreen(vm: CategoryRuleEditViewModel, onBack: () -> Unit, onPickBook: () -> Unit, onPickCategory: () -> Unit) {
    Column(Modifier.fillMaxSize()) {
        BackTopBar(stringResource(R.string.edit_category), onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp)) {
            ThemeCard(Modifier.fillMaxWidth()) {
                CategoryRuleSummary(vm.spec, Modifier.padding(12.dp), onCondition = vm::openCondition, onConnector = vm::toggleConnector,
                    onBook = onPickBook, onCategory = onPickCategory, onRemark = vm::openRemark) {
                    TagChip("+ " + stringResource(R.string.add), Modifier.testTag(CategoryRuleEditTags.ADD), onClick = vm::openPicker)
                }
            }
        }
        ThemePrimaryButton(vm::save, stringResource(R.string.btn_save), Modifier.fillMaxWidth().padding(16.dp).testTag(CategoryRuleEditTags.SAVE))
    }
    when (val e = vm.editor) {
        null -> {}
        RuleEditor.Picker -> Sheet(stringResource(R.string.add), vm::dismiss) {
            ConditionKind.entries.forEach { k ->
                TagChip(stringResource(k.label), Modifier.testTag(CategoryRuleEditTags.kind(k)), onClick = { vm.choose(k) })
            }
        }
        RuleEditor.Remark -> {
            var r by remember { mutableStateOf(vm.spec.remark) }
            Sheet(stringResource(R.string.remark_input), vm::dismiss, onApply = { vm.setRemark(r) }) {
                ThemeTextField(r, { r = it }, Modifier.fillMaxWidth().testTag(CategoryRuleEditTags.FIELD1), placeholder = stringResource(R.string.remark_hint))
            }
        }
        is RuleEditor.Condition -> ConditionSheet(vm, e)
    }
}

@Composable
private fun ConditionSheet(vm: CategoryRuleEditViewModel, e: RuleEditor.Condition) {
    val onRemove = e.index?.let { i -> { vm.deleteCondition(i) } }
    val title = stringResource(e.kind.label)
    when (e.kind) {
        ConditionKind.MONEY -> {
            var lo by remember { mutableStateOf(e.data["minAmount"]?.toString()?.takeIf { it != "0.0" }.orEmpty()) }
            var hi by remember { mutableStateOf(e.data["maxAmount"]?.toString()?.takeIf { it != "0.0" }.orEmpty()) }
            Sheet(stringResource(R.string.money_range), vm::dismiss, { vm.applyMoney(e.index, lo, hi) }, onRemove) {
                Field(lo, { lo = it }, R.string.lower_money, CategoryRuleEditTags.FIELD1)
                Field(hi, { hi = it }, R.string.higher_money, CategoryRuleEditTags.FIELD2)
            }
        }
        ConditionKind.TIME -> {
            var lo by remember { mutableStateOf(e.data["minTime"]?.toString() ?: "0:0") }
            var hi by remember { mutableStateOf(e.data["maxTime"]?.toString() ?: "23:59") }
            Sheet(title, vm::dismiss, { vm.applyTime(e.index, lo, hi) }, onRemove) {
                Field(lo, { lo = it }, R.string.select_time_lower, CategoryRuleEditTags.FIELD1)
                Field(hi, { hi = it }, R.string.select_time_higher, CategoryRuleEditTags.FIELD2)
            }
        }
        ConditionKind.SHOP, ConditionKind.ITEM -> {
            var regex by remember { mutableStateOf((e.data["select"] as? Number)?.toInt() == 1) }
            var content by remember { mutableStateOf(e.data["content"]?.toString().orEmpty()) }
            Sheet(stringResource(if (e.kind == ConditionKind.ITEM) R.string.shop_item_input else R.string.shop_input), vm::dismiss,
                { vm.applyText(e.index, e.kind, regex, content) }, onRemove) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TagChip(stringResource(R.string.input_contains), selected = !regex, onClick = { regex = false })
                    TagChip(stringResource(R.string.input_regex), Modifier.testTag(CategoryRuleEditTags.REGEX), selected = regex, onClick = { regex = true })
                }
                Field(content, { content = it }, R.string.regex, CategoryRuleEditTags.FIELD1)
            }
        }
        ConditionKind.BILL_TYPE -> Sheet(title, vm::dismiss, onRemove = onRemove) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TagChip(stringResource(R.string.type_for_pay), Modifier.testTag(CategoryRuleEditTags.EXPEND), onClick = { vm.applyBillType(e.index, false) })
                TagChip(stringResource(R.string.type_for_income), Modifier.testTag(CategoryRuleEditTags.INCOME), onClick = { vm.applyBillType(e.index, true) })
            }
        }
    }
}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: Int, tag: String) {
    ThemeTextField(value, onChange, Modifier.fillMaxWidth().testTag(tag), label = stringResource(label))
}

@Composable
private fun Sheet(title: String, onDismiss: () -> Unit, onApply: (() -> Unit)? = null, onRemove: (() -> Unit)? = null, content: @Composable () -> Unit) {
    ThemeBottomSheet(onDismissRequest = onDismiss) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ThemeText(title, AnkioTheme.textStyles.title2, AnkioTheme.colorScheme.onSurface)
            content()
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (onRemove != null) ThemeSecondaryButton(onRemove, stringResource(R.string.delete), Modifier.weight(1f).testTag(CategoryRuleEditTags.REMOVE))
                if (onApply != null) ThemePrimaryButton(onApply, stringResource(R.string.sure_msg), Modifier.weight(1f).testTag(CategoryRuleEditTags.APPLY))
            }
        }
    }
}
