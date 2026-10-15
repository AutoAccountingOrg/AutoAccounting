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

package net.ankio.auto.ui.screen.common

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * 通用分页加载状态，替代旧 BasePageFragment 的分页逻辑。
 * 页码从 1 开始；某页返回数量 < pageSize 视为到底。
 */
class PagedList<T>(
    private val scope: CoroutineScope,
    private val pageSize: Int = 30,
    private val loader: suspend (page: Int, pageSize: Int) -> List<T>,
) {
    var items by mutableStateOf<List<T>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var endReached by mutableStateOf(false)
        private set
    /** 至少完成过一次加载（用于区分"加载中"与"空"） */
    var loaded by mutableStateOf(false)
        private set

    private var page = 0
    private var job: Job? = null

    fun reload() {
        job?.cancel()
        page = 0
        endReached = false
        loading = false
        job = scope.launch { loadNext(reset = true) }
    }

    fun loadMore() {
        if (loading || endReached) return
        job = scope.launch { loadNext(reset = false) }
    }

    private suspend fun loadNext(reset: Boolean) {
        loading = true
        val next = page + 1
        val data = runCatching { loader(next, pageSize) }.getOrDefault(emptyList())
        page = next
        items = if (reset) data else items + data
        endReached = data.size < pageSize
        loading = false
        loaded = true
    }

    /** 本地替换一项（编辑后无需整页刷新） */
    fun replace(predicate: (T) -> Boolean, item: T) {
        items = items.map { if (predicate(it)) item else it }
    }

    /** 本地移动一项（拖拽/上下移排序） */
    fun move(from: Int, to: Int) {
        if (from !in items.indices || to !in items.indices || from == to) return
        items = items.toMutableList().apply { add(to, removeAt(from)) }
    }

    fun removeWhere(predicate: (T) -> Boolean) {
        items = items.filterNot(predicate)
    }
}
