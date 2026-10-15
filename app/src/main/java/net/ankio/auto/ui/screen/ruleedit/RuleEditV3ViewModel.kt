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

package net.ankio.auto.ui.screen.ruleedit

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.Gson
import com.google.gson.JsonObject
import kotlinx.coroutines.launch
import net.ankio.auto.R
import org.ezbook.server.db.model.RuleModel

interface RuleEditRepository {
    suspend fun save(rule: RuleModel)
    suspend fun run(js: String): String
    suspend fun aiRegex(testData: String, existingRegex: String): JsonObject?
}

sealed interface RuleEditEvent {
    data class Toast(val res: Int, val arg: String? = null, val error: Boolean = true) : RuleEditEvent
    data class Result(val text: String) : RuleEditEvent
    data object Saved : RuleEditEvent
}

class RuleEditV3ViewModel(
    val rule: RuleModel,
    private val repo: RuleEditRepository,
    private val onEvent: (RuleEditEvent) -> Unit,
) : ViewModel() {
    /** 进行中操作的提示（字符串资源），null 表示空闲 */
    var busy by mutableStateOf<Int?>(null); private set
    var runJs: ((String) -> Unit)? = null; private set

    fun onWebReady(js: (String) -> Unit) { runJs = js; js("webviewCallback.setData(${rule.struct})") }

    private fun form(raw: String?): JsonObject? {
        if (raw == null || raw == "null") { onEvent(RuleEditEvent.Toast(R.string.error_text)); return null }
        return RuleJsBuilder.parseForm(raw) ?: run { onEvent(RuleEditEvent.Toast(R.string.rule_parse_form_failed)); null }
    }

    fun save(raw: String?) {
        val f = form(raw) ?: return
        val js = runCatching { RuleJsBuilder.ruleJs(f) }.getOrElse { onEvent(RuleEditEvent.Toast(R.string.rule_save_failed)); return }
        rule.struct = Gson().toJson(f)
        rule.name = f.get("name")?.asString ?: rule.name
        rule.js = js
        viewModelScope.launch {
            runCatching { repo.save(rule) }
                .onSuccess { onEvent(RuleEditEvent.Toast(R.string.js_saved, error = false)); onEvent(RuleEditEvent.Saved) }
                .onFailure { onEvent(RuleEditEvent.Toast(R.string.rule_save_failed)) }
        }
    }

    fun test(raw: String?) {
        val f = form(raw) ?: return
        val exec = runCatching {
            RuleJsBuilder.executableJs(f.get("systemRuleName").asString, f.get("testData").asString, RuleJsBuilder.ruleJs(f))
        }.getOrElse { onEvent(RuleEditEvent.Toast(R.string.rule_test_failed)); return }
        busy = R.string.js_executing
        viewModelScope.launch {
            runCatching { repo.run(exec) }
                .onSuccess { if (it.isNotBlank()) onEvent(RuleEditEvent.Result(RuleJsBuilder.pretty(it))) else onEvent(RuleEditEvent.Toast(R.string.no_rule_hint)) }
                .onFailure { onEvent(RuleEditEvent.Toast(R.string.error_text, it.message)) }
            busy = null
        }
    }

    fun ai(raw: String?) {
        val f = form(raw) ?: return
        val testData = f.get("testData")?.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.isNotBlank() }
            ?: run { onEvent(RuleEditEvent.Toast(R.string.rule_test_data_required)); return }
        val regex = f.get("regex")?.takeIf { it.isJsonPrimitive }?.asString ?: ""
        busy = R.string.rule_ai_generating
        viewModelScope.launch {
            val r = runCatching { repo.aiRegex(testData, regex) }.getOrNull()
            busy = null
            when {
                r == null -> onEvent(RuleEditEvent.Toast(R.string.rule_ai_generate_failed))
                r.has("error") -> onEvent(RuleEditEvent.Toast(R.string.rule_ai_generate_failed_with_reason, r.get("error").asString))
                else -> {
                    r.addProperty("testData", testData)
                    runJs?.invoke("webviewCallback.setData($r)")
                    onEvent(RuleEditEvent.Toast(R.string.rule_ai_generate_success, error = false))
                }
            }
        }
    }
}
