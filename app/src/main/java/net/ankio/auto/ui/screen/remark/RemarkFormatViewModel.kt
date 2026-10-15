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

package net.ankio.auto.ui.screen.remark

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import net.ankio.auto.utils.PrefManager

/**
 * 备注模板编辑。读写 PrefManager.noteFormat（与服务端 BillMerger.getRemark 的占位符一致）。
 */
class RemarkFormatViewModel(
    private val load: () -> String = { PrefManager.noteFormat },
    private val persist: (String) -> Unit = { PrefManager.noteFormat = it },
) : ViewModel() {

    var template by mutableStateOf(load())
        private set

    fun onTemplateChange(value: String) { template = value }

    /** 插入占位符。ThemeTextField 不暴露光标，统一追加到末尾 */
    fun insert(token: String) { template += token }

    fun save() = persist(template.trim())

    companion object {
        /** 支持的占位符（与服务端替换逻辑保持一致） */
        val PLACEHOLDERS = listOf(
            "【商户名称】", "【商品名称】", "【金额】", "【分类】", "【账本】", "【来源】",
            "【原始资产】", "【目标资产】", "【渠道】",
            "【规则名称】", "【AI】", "【货币类型】", "【手续费】", "【标签】", "【交易类型】", "【时间】",
        )
    }
}
