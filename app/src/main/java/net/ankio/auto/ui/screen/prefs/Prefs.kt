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

package net.ankio.auto.ui.screen.prefs

import android.content.Context
import androidx.annotation.ArrayRes
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 声明式设置项，替代 androidx.preference 的 XML + PreferenceDataStore。
 * 读写都经由闭包，页面定义只描述"是什么"，渲染统一由 [PrefsScreen] 完成。
 */
sealed interface Pref {
    val key: String
    @get:DrawableRes val icon: Int
    @get:StringRes val title: Int
    /** 是否可用（每次重组时求值） */
    val enabled: () -> Boolean
}

class SwitchPref(
    override val key: String,
    override val icon: Int,
    override val title: Int,
    @param:StringRes val summary: Int?,
    val get: () -> Boolean,
    val set: (Boolean) -> Unit,
    override val enabled: () -> Boolean = { true },
    /** 动态摘要，优先于 [summary] */
    val dynamicSummary: ((Context) -> String)? = null,
) : Pref

/** 单选；[options] 返回 (显示文本, 值) 列表 */
class ChoicePref(
    override val key: String,
    override val icon: Int,
    override val title: Int,
    val options: (Context) -> List<Pair<String, String>>,
    val get: () -> String,
    val set: (String) -> Unit,
    override val enabled: () -> Boolean = { true },
) : Pref {
    constructor(
        key: String, icon: Int, title: Int, @ArrayRes entries: Int, @ArrayRes values: Int,
        get: () -> String, set: (String) -> Unit, enabled: () -> Boolean = { true },
    ) : this(key, icon, title, { ctx ->
        ctx.resources.getStringArray(entries).zip(ctx.resources.getStringArray(values))
    }, get, set, enabled)
}

class ClickPref(
    override val key: String,
    override val icon: Int,
    override val title: Int,
    val summary: (Context) -> String?,
    val onClick: () -> Unit,
    override val enabled: () -> Boolean = { true },
) : Pref

/** 点击后弹出文本编辑面板；[set] 返回 false 表示输入无效（面板保持打开） */
class TextPref(
    override val key: String,
    override val icon: Int,
    override val title: Int,
    val summary: (Context) -> String?,
    val get: () -> String,
    val set: (String) -> Boolean,
    val multiLine: Boolean = false,
    val numeric: Boolean = false,
    override val enabled: () -> Boolean = { true },
    val password: Boolean = false,
    val placeholder: String = "",
) : Pref

class PrefSection(@param:StringRes val title: Int, val items: List<Pref>)

/** 设置页状态：[version] 每次写入后自增，驱动摘要/可用性重算 */
class PrefsController(val sections: List<PrefSection>) {
    var version by mutableIntStateOf(0); private set
    var editing by mutableStateOf<TextPref?>(null); private set

    fun find(key: String) = sections.flatMap { it.items }.first { it.key == key }

    fun toggle(p: SwitchPref, v: Boolean) { if (!p.enabled()) return; p.set(v); version++ }
    fun choose(p: ChoicePref, v: String) { if (!p.enabled()) return; p.set(v); version++ }
    fun click(p: Pref) {
        if (!p.enabled()) return
        when (p) {
            is ClickPref -> p.onClick()
            is TextPref -> editing = p
            is SwitchPref -> toggle(p, !p.get())
            is ChoicePref -> Unit
        }
    }
    fun cancelEdit() { editing = null }
    fun submitEdit(text: String) {
        val p = editing ?: return
        if (p.set(text)) { editing = null; version++ }
    }
    /** 外部状态变化（如 onResume）后刷新 */
    fun invalidate() { version++ }
}

/** 截断长文本作摘要 */
fun previewText(text: String, max: Int = 100) = if (text.length > max) text.take(max) + "..." else text
