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

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import net.ankio.auto.R

/**
 * 分类规则的结构化表示。element 字段是 JSON 数组：
 * 前若干项为条件（含 js/text/type，可选 jsPre 连接符），最后一项为结果（book/category/id/remark）。
 */
data class CategoryRuleSpec(
    val conditions: List<Map<String, Any>> = emptyList(),
    val book: String = DEFAULT_BOOK,
    val category: String = DEFAULT_CATEGORY,
    val bookId: String = "-1",
    val remark: String = "",
) {
    companion object {
        const val DEFAULT_BOOK = "默认账本"
        const val DEFAULT_CATEGORY = "其他"

        fun parse(element: String?): CategoryRuleSpec {
            val type = object : TypeToken<MutableList<HashMap<String, Any>>>() {}.type
            val list: MutableList<HashMap<String, Any>> =
                runCatching { Gson().fromJson<MutableList<HashMap<String, Any>>>(element, type) }.getOrNull()
                    ?.takeIf { it.isNotEmpty() } ?: return CategoryRuleSpec()
            val last = list.removeAt(list.lastIndex)
            return CategoryRuleSpec(
                conditions = list.filter { it.containsKey("js") },
                book = last["book"]?.toString() ?: DEFAULT_BOOK,
                category = last["category"]?.toString() ?: DEFAULT_CATEGORY,
                bookId = last["id"]?.toString() ?: "-1",
                remark = last["remark"]?.toString() ?: "",
            )
        }
    }

    /** 条件是否用"且"连接（首个条件没有连接符） */
    fun isAnd(index: Int) = (conditions.getOrNull(index)?.get("jsPre") as? String)?.contains("||") != true

    /** 生成 js 与 element；与旧编辑器输出保持一致 */
    fun build(): Pair<String, String> {
        val parts = mutableListOf<String>()
        val out = mutableListOf<Map<String, Any>>()
        conditions.filter { !(it.containsKey("content") && it["content"].toString().isEmpty()) }.forEachIndexed { i, c ->
            val m = c.toMutableMap()
            if (i == 0) m.remove("jsPre") else {
                if (!m.containsKey("jsPre")) m["jsPre"] = " && "
                parts += m["jsPre"] as String
            }
            parts += m["js"] as String
            out += m
        }
        out += mapOf("book" to book, "category" to category, "id" to bookId, "remark" to remark)
        val js = "if(${parts.joinToString("")}){ return { book:'$book',category:'$category',remark:'$remark'} }"
        return js to Gson().toJson(out)
    }

    /** 校验失败返回提示字符串资源 */
    fun validate(): Int? = when {
        conditions.isEmpty() -> R.string.useless_condition
        book.isEmpty() -> R.string.useless_book
        category.isEmpty() -> R.string.useless_category
        else -> null
    }

    fun upsert(index: Int?, cond: Map<String, Any>): CategoryRuleSpec {
        val list = conditions.toMutableList()
        if (index != null && index in list.indices) {
            list[index] = cond + (list[index]["jsPre"]?.let { mapOf("jsPre" to it) } ?: emptyMap())
        } else list += cond
        return copy(conditions = list)
    }

    fun remove(index: Int) = copy(conditions = conditions.filterIndexed { i, _ -> i != index })

    fun toggleConnector(index: Int): CategoryRuleSpec {
        if (index <= 0 || index !in conditions.indices) return this
        val list = conditions.toMutableList()
        list[index] = list[index] + ("jsPre" to if (isAnd(index)) " || " else " && ")
        return copy(conditions = list)
    }
}

/** 条件构造器；text 由调用方按资源格式化（res, args） */
object RuleConditions {
    fun money(min: Float, max: Float, fmt: (Int, List<String>) -> String): Map<String, Any>? {
        val (js, text) = when {
            max == 0f && min > 0 -> "money > $min" to fmt(R.string.money_max_info, listOf(min.toString()))
            min == 0f && max > 0 -> "money < $max" to fmt(R.string.money_min_info, listOf(max.toString()))
            min > 0 && max > min -> "money < $max && money > $min" to fmt(R.string.money_range_info, listOf(min.toString(), max.toString()))
            min > 0 && max == min -> "money == $min" to fmt(R.string.money_equal_info, listOf(min.toString()))
            else -> return null
        }
        return mapOf("js" to js, "minAmount" to min, "maxAmount" to max, "text" to text, "type" to "moneyRange")
    }

    fun time(min: String, max: String, fmt: (Int, List<String>) -> String): Map<String, Any> = mapOf(
        "js" to "common.isTimeInRange('$min','$max',time)", "minTime" to min, "maxTime" to max,
        "text" to fmt(R.string.time_range, listOf(min, max)), "type" to "timeRange",
    )

    /** type: shopName / shopItem；regex=false 为包含匹配 */
    fun text(type: String, regex: Boolean, content: String, label: String, fmt: (Int, List<String>) -> String): Map<String, Any>? {
        if (content.isBlank()) return null
        val c = content.trim()
        val js = if (regex) "$type.match(/$c/)" else "$type.indexOf(\"$c\")!==-1"
        val text = fmt(if (regex) R.string.shop_name_regex else R.string.shop_name_contains, listOf(label, c))
        return mapOf("type" to type, "js" to js, "text" to text, "select" to if (regex) 1 else 0, "content" to c)
    }

    fun billType(income: Boolean, label: String, fmt: (Int, List<String>) -> String): Map<String, Any> = mapOf(
        "js" to if (income) "type === 'Income'" else "type === 'Expend'", "type" to "type",
        "text" to fmt(R.string.type_pay, listOf(label)),
    )
}
