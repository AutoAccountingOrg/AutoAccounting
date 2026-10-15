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

package net.ankio.auto.ui.screen.whitelist

import android.content.Context
import android.content.pm.ApplicationInfo
import android.graphics.drawable.Drawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.ankio.auto.utils.PrefManager

data class WhiteListApp(
    val packageName: String,
    val name: String,
    val system: Boolean,
    val versionName: String = "",
)

interface WhiteListRepository {
    suspend fun installed(): List<WhiteListApp>
    var whiteList: List<String>
    fun icon(packageName: String): Drawable? = null

    class Default(private val context: Context) : WhiteListRepository {
        private val pm get() = context.packageManager
        override suspend fun installed() = withContext(Dispatchers.IO) {
            pm.getInstalledApplications(0).map {
                WhiteListApp(
                    packageName = it.packageName,
                    name = runCatching { it.loadLabel(pm).toString() }.getOrDefault(""),
                    system = (it.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    versionName = runCatching { pm.getPackageInfo(it.packageName, 0).versionName }.getOrNull() ?: "",
                )
            }
        }
        override var whiteList: List<String>
            get() = PrefManager.appWhiteList
            set(v) { PrefManager.appWhiteList = v.toMutableList() }
        override fun icon(packageName: String) = runCatching { pm.getApplicationIcon(packageName) }.getOrNull()
    }
}

private val financialKeywords = listOf("bank", "finance", "wallet", "pay", "支付", "银行", "钱包")

/** 排序：已选 → 金融关键词 → 用户应用 → 名称/包名（与旧实现一致） */
fun sortWhiteList(apps: List<WhiteListApp>, selected: Set<String>): List<WhiteListApp> =
    apps.sortedWith(
        compareByDescending<WhiteListApp> { it.packageName in selected }
            .thenByDescending { a -> financialKeywords.any { a.packageName.contains(it, true) || a.name.contains(it, true) } }
            .thenByDescending { !it.system }
            .thenBy { it.name.ifEmpty { it.packageName } }
    )

class AppWhiteListViewModel(private val repo: WhiteListRepository) : ViewModel() {

    private var all: List<WhiteListApp> = emptyList()
    var selected by mutableStateOf(repo.whiteList.toSet()); private set
    var query by mutableStateOf(""); private set
    var apps by mutableStateOf<List<WhiteListApp>>(emptyList()); private set
    var loaded by mutableStateOf(false); private set

    init {
        viewModelScope.launch {
            all = repo.installed()
            // 排序只在加载/搜索时进行，勾选不立即跳动位置
            apply()
            loaded = true
        }
    }

    private fun apply() {
        val q = query
        val filtered = if (q.isEmpty()) all else all.filter { it.name.contains(q, true) || it.packageName.contains(q, true) }
        apps = sortWhiteList(filtered, selected)
    }

    fun onQuery(q: String) { query = q; apply() }

    fun toggle(app: WhiteListApp) {
        selected = if (app.packageName in selected) selected - app.packageName else selected + app.packageName
        // 保留原有顺序，仅追加/移除
        val cur = repo.whiteList
        repo.whiteList = if (app.packageName in selected) cur + app.packageName else cur.filter { it != app.packageName }
    }

    fun icon(pkg: String) = repo.icon(pkg)
}
