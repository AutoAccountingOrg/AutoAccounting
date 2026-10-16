package org.ezbook.server.tools

import com.google.gson.JsonObject
import com.google.gson.JsonParser

/**
 * 从模型输出中宽松提取第一个完整 JSON 对象：
 * 去掉 <think>…</think>、```json 代码块围栏与前后说明文字，按括号配对（忽略字符串内括号）截取。
 * 无法得到可解析的对象时返回 null。
 */
fun extractJsonObject(raw: String?): String? {
    if (raw.isNullOrBlank()) return null
    var s = raw.replace(Regex("(?si)<think\\b[^>]*>.*?</think>"), "")
    s = s.replace(Regex("(?si)^.*?</think>"), "")          // 只有闭合标签的情况
    s = s.replace(Regex("```[a-zA-Z]*"), "")
    var from = s.indexOf('{')
    while (from >= 0) {
        val end = matchingBrace(s, from)
        if (end < 0) return null
        val cand = s.substring(from, end + 1)
        if (runCatching { JsonParser.parseString(cand) is JsonObject }.getOrDefault(false)) return cand
        from = s.indexOf('{', from + 1)
    }
    return null
}

private fun matchingBrace(s: String, start: Int): Int {
    var depth = 0
    var inStr = false
    var esc = false
    for (i in start until s.length) {
        val c = s[i]
        if (inStr) {
            if (esc) esc = false else if (c == '\\') esc = true else if (c == '"') inStr = false
            continue
        }
        when (c) {
            '"' -> inStr = true
            '{' -> depth++
            '}' -> { depth--; if (depth == 0) return i }
        }
    }
    return -1
}
