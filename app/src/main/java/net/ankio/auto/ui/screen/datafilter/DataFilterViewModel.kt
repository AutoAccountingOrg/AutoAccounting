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

package net.ankio.auto.ui.screen.datafilter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import net.ankio.auto.utils.PrefManager

/** 白名单 / 黑名单的持久化，抽象出来便于测试 */
interface DataFilterStore {
    var whitelist: String
    var blacklist: String

    /** 默认实现：读写 [PrefManager] */
    object Pref : DataFilterStore {
        override var whitelist: String
            get() = PrefManager.dataFilter
            set(value) { PrefManager.dataFilter = value }
        override var blacklist: String
            get() = PrefManager.dataFilterBlacklist
            set(value) { PrefManager.dataFilterBlacklist = value }
    }
}

/**
 * 数据过滤条件页面状态。
 * - 白名单：数据必须包含任一关键词才进入分析
 * - 黑名单：匹配白名单后，包含任一黑名单关键词则排除
 * - 每行一个关键词，保存时去掉空行与首尾空白
 */
class DataFilterViewModel(
    private val store: DataFilterStore = DataFilterStore.Pref,
) : ViewModel() {

    var whitelist by mutableStateOf(store.whitelist)
        private set
    var blacklist by mutableStateOf(store.blacklist)
        private set

    fun onWhitelistChange(value: String) { whitelist = value }
    fun onBlacklistChange(value: String) { blacklist = value }

    fun save() {
        store.whitelist = normalize(whitelist)
        store.blacklist = normalize(blacklist)
    }

    companion object {
        /** 每行一个关键词：去首尾空白、去空行、去重并保持顺序 */
        fun normalize(text: String): String =
            text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().joinToString("\n")
    }
}
