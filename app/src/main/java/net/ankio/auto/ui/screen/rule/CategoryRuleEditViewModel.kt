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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import org.ezbook.server.db.model.CategoryRuleModel

/** 条件种类（顺序即"添加条件"菜单顺序） */
enum class ConditionKind(val label: Int, val type: String) {
    MONEY(R.string.type_money, "moneyRange"),
    TIME(R.string.type_time, "timeRange"),
    SHOP(R.string.type_shop, "shopName"),
    ITEM(R.string.type_item, "shopItem"),
    BILL_TYPE(R.string.type_type, "type");

    companion object { fun of(type: Any?) = entries.firstOrNull { it.type == type } }
}

/** 当前打开的编辑面板 */
sealed interface RuleEditor {
    data object Picker : RuleEditor
    data class Condition(val kind: ConditionKind, val index: Int?, val data: Map<String, Any> = emptyMap()) : RuleEditor
    data object Remark : RuleEditor
}

private val TIME_RE = Regex("^([01]?\\d|2[0-3]):[0-5]?\\d$")
fun isValidTime(t: String) = TIME_RE.matches(t.trim())

class CategoryRuleEditViewModel(
    model: CategoryRuleModel?,
    private val save: suspend (CategoryRuleModel) -> Unit,
    private val fmt: (Int, List<String>) -> String,
    private val toast: (Int) -> Unit,
    private val onSaved: () -> Unit,
) : ViewModel() {
    private val rule = model ?: CategoryRuleModel()
    var spec by mutableStateOf(CategoryRuleSpec.parse(model?.element)); private set
    var editor by mutableStateOf<RuleEditor?>(null); private set

    fun openPicker() { editor = RuleEditor.Picker }
    fun choose(kind: ConditionKind) { editor = RuleEditor.Condition(kind, null) }
    fun openCondition(i: Int) {
        val c = spec.conditions.getOrNull(i) ?: return
        editor = ConditionKind.of(c["type"])?.let { RuleEditor.Condition(it, i, c) }
    }
    fun openRemark() { editor = RuleEditor.Remark }
    fun dismiss() { editor = null }

    private fun apply(index: Int?, cond: Map<String, Any>?, error: Int) {
        if (cond == null) { toast(error); return }
        spec = spec.upsert(index, cond); editor = null
    }

    fun applyMoney(index: Int?, min: String, max: String) {
        val lo = min.trim().toFloatOrNull() ?: 0f
        val hi = max.trim().toFloatOrNull() ?: 0f
        apply(index, RuleConditions.money(lo, hi, fmt), R.string.money_error)
    }

    fun applyTime(index: Int?, min: String, max: String) {
        if (!isValidTime(min) || !isValidTime(max)) { toast(R.string.time_format_error); return }
        apply(index, RuleConditions.time(min.trim(), max.trim(), fmt), R.string.time_format_error)
    }

    fun applyText(index: Int?, kind: ConditionKind, regex: Boolean, content: String) {
        val label = fmt(if (kind == ConditionKind.ITEM) R.string.shop_item_name else R.string.shop_name, emptyList())
        apply(index, RuleConditions.text(kind.type, regex, content, label, fmt), R.string.regex)
    }

    fun applyBillType(index: Int?, income: Boolean) {
        val label = fmt(if (income) R.string.type_for_income else R.string.type_for_pay, emptyList())
        apply(index, RuleConditions.billType(income, label, fmt), R.string.error_text)
    }

    fun deleteCondition(i: Int) { spec = spec.remove(i); editor = null }
    fun toggleConnector(i: Int) { spec = spec.toggleConnector(i) }
    fun setRemark(r: String) { spec = spec.copy(remark = r.trim()); editor = null }
    fun setBook(name: String, id: String) { spec = spec.copy(book = name, bookId = id) }
    fun setCategory(name: String) { spec = spec.copy(category = name) }

    fun save() {
        spec.validate()?.let { toast(it); return }
        val (js, element) = spec.build()
        rule.js = js; rule.element = element; rule.creator = "user"
        viewModelScope.launch {
            runCatching { save(rule) }
                .onSuccess { toast(R.string.save_rule_success); onSaved() }
                .onFailure { toast(R.string.error_text) }
        }
    }
}
