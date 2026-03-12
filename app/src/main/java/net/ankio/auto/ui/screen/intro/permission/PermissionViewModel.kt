/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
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

package net.ankio.auto.ui.screen.intro.permission

import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 权限卡片三种状态 */
enum class PermState { GRANTED, MISSING_REQUIRED, MISSING_OPTIONAL }

/** 权限申请页 ViewModel */
class PermissionViewModel : ViewModel() {

    /** 各权限项状态，供 Compose 订阅 */
    val states = mutableStateListOf<PermState>()

    /** 手风琴展开索引，-1 表示全部收起 */
    val expandedIndexState = mutableIntStateOf(-1)

    /** 在 IO 线程批量刷新权限状态 */
    fun refreshStates(perms: List<Pair<() -> Boolean, Boolean>>) {
        viewModelScope.launch {
            val results = withContext(Dispatchers.IO) {
                perms.map { it.first() }
            }
            while (states.size < perms.size) states.add(PermState.MISSING_REQUIRED)
            while (states.size > perms.size) states.removeAt(states.lastIndex)
            results.forEachIndexed { i, granted ->
                val isRequired = perms[i].second
                states[i] = when {
                    granted -> PermState.GRANTED
                    isRequired -> PermState.MISSING_REQUIRED
                    else -> PermState.MISSING_OPTIONAL
                }
            }
        }
    }

    /** 设置手风琴展开索引 */
    fun setExpandedIndex(index: Int) {
        expandedIndexState.intValue = index
    }
}
