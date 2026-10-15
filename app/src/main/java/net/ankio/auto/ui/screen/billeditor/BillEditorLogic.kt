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

import com.google.gson.Gson
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel
import org.ezbook.server.db.model.CategoryRuleModel

/** 编辑器用到的功能开关（宿主从 PrefManager 读取，测试直接构造） */
data class BillEditorFeatures(
    val assetManage: Boolean = true,
    val debt: Boolean = true,
    val reimbursement: Boolean = true,
    val fee: Boolean = true,
    val multiCurrency: Boolean = false,
    val tag: Boolean = true,
    val flagNotCount: Boolean = true,
    val flagNotBudget: Boolean = true,
    val showRuleName: Boolean = true,
)

/** 账户区域布局 */
enum class AccountLayout { SINGLE, SINGLE_WITH_BILLS, TRANSFER, ACCOUNT_TO_PERSON, PERSON_TO_ACCOUNT }

object BillEditorLogic {
    fun mainTypes(f: BillEditorFeatures) = buildList {
        add(BillType.Expend); add(BillType.Income)
        if (f.assetManage) add(BillType.Transfer)
    }

    /** 某主类型下可选的子类型（顺序与旧 chip 组一致） */
    fun subTypes(main: BillType, f: BillEditorFeatures): List<BillType> {
        val debt = f.assetManage && f.debt
        return when (main) {
            BillType.Expend -> buildList {
                if (f.reimbursement) add(BillType.ExpendReimbursement)
                if (debt) { add(BillType.ExpendLending); add(BillType.ExpendRepayment) }
            }
            BillType.Income -> buildList {
                if (f.reimbursement) add(BillType.IncomeReimbursement)
                if (debt) { add(BillType.IncomeLending); add(BillType.IncomeRepayment) }
                add(BillType.IncomeRefund)
            }
            else -> emptyList()
        }
    }

    fun accountLayout(t: BillType) = when (t) {
        BillType.Expend, BillType.Income, BillType.ExpendReimbursement -> AccountLayout.SINGLE
        BillType.IncomeRefund, BillType.IncomeReimbursement -> AccountLayout.SINGLE_WITH_BILLS
        BillType.Transfer -> AccountLayout.TRANSFER
        BillType.ExpendLending, BillType.ExpendRepayment -> AccountLayout.ACCOUNT_TO_PERSON
        BillType.IncomeLending, BillType.IncomeRepayment -> AccountLayout.PERSON_TO_ACCOUNT
    }

    /** 选资产后写回：first=左侧账户 */
    fun setAccount(bill: BillInfoModel, first: Boolean, name: String) {
        when (accountLayout(bill.type)) {
            AccountLayout.SINGLE, AccountLayout.SINGLE_WITH_BILLS -> bill.accountNameFrom = name
            AccountLayout.TRANSFER -> if (first) bill.accountNameFrom = name else bill.accountNameTo = name
            AccountLayout.ACCOUNT_TO_PERSON -> if (first) bill.accountNameFrom = name
            AccountLayout.PERSON_TO_ACCOUNT -> if (!first) bill.accountNameTo = name
        }
    }

    fun swap(bill: BillInfoModel) { val f = bill.accountNameFrom; bill.accountNameFrom = bill.accountNameTo; bill.accountNameTo = f }

    fun chosenBills(bill: BillInfoModel) = bill.extendData.split(", ").map { it.trim() }.filter { it.isNotEmpty() }

    fun showFee(main: BillType, f: BillEditorFeatures) = f.fee && (main == BillType.Expend || main == BillType.Transfer)

    fun showTags(t: BillType, f: BillEditorFeatures) = f.tag && t !in setOf(BillType.ExpendLending, BillType.ExpendRepayment, BillType.IncomeLending, BillType.IncomeRepayment)

    /** 记住资产映射：原始名 -> 新名 */
    fun assetMapPairs(b: BillInfoModel): List<Pair<String, String>> = when (accountLayout(b.type)) {
        AccountLayout.SINGLE, AccountLayout.SINGLE_WITH_BILLS, AccountLayout.ACCOUNT_TO_PERSON -> listOf(b.rawAccountNameFrom to b.accountNameFrom)
        AccountLayout.TRANSFER -> listOf(b.rawAccountNameFrom to b.accountNameFrom, b.rawAccountNameTo to b.accountNameTo)
        AccountLayout.PERSON_TO_ACCOUNT -> listOf(b.rawAccountNameTo to b.accountNameTo)
    }.filter { (raw, cur) -> raw.isNotBlank() && cur.isNotBlank() && raw != cur }

    fun sanitizeForRule(input: String): String = if (input.isEmpty()) input else input
        .replace(Regex("[¥$€£￥]?\\d+\\.?\\d*\\s?[元円]?"), "")
        .replace(Regex("\\d+"), "")
        .replace(Regex("[A-Za-z]{6,}"), "")
        .replace(Regex("[\\s\\-_/]+"), " ")
        .trim()

    private fun esc(s: String) = s.replace("\\", "\\\\").replace("\"", "\\\"")

    /** 根据商户/商品自动生成分类规则；无可用关键词返回 null */
    fun autoCategoryRule(b: BillInfoModel): CategoryRuleModel? {
        val shopName = sanitizeForRule(b.shopName.trim())
        val shopItem = sanitizeForRule(b.shopItem.trim())
        if (shopName.isEmpty() && shopItem.isEmpty()) return null
        val elements = mutableListOf<Map<String, Any>>()
        val conds = mutableListOf<String>()
        if (shopName.isNotEmpty()) {
            val js = "shopName.indexOf(\"${esc(shopName)}\")!==-1"
            elements += mapOf("type" to "shopName", "js" to js, "text" to "商家包含【$shopName】", "select" to 0, "content" to shopName); conds += js
        }
        if (shopItem.isNotEmpty()) {
            val js = "shopItem.indexOf(\"${esc(shopItem)}\")!==-1"
            elements += mapOf("type" to "shopItem", "js" to js, "text" to "商品包含【$shopItem】", "select" to 0, "content" to shopItem); conds += js
        }
        elements += mapOf("book" to b.bookName, "category" to b.cateName, "id" to "-1")
        return CategoryRuleModel().apply {
            creator = "system"; enabled = true; sort = 0
            element = Gson().toJson(elements)
            js = "if(${conds.joinToString(" && ")}){ return { book:'${b.bookName}',category:'${b.cateName}'} }"
        }
    }

    /** 规则名去掉来源前缀，用于搜索规则 */
    fun ruleSearchKey(ruleName: String) = ruleName.removePrefix("通知·").removePrefix("数据·").removePrefix("OCR·").trim()
}
