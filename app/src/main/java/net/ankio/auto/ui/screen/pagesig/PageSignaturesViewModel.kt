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

package net.ankio.auto.ui.screen.pagesig

import android.graphics.drawable.Drawable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import net.ankio.auto.service.ocr.PageSignature
import net.ankio.auto.service.ocr.PageSignatureManager
import net.ankio.auto.utils.getAppInfoFromPackageName

/** 已记住页面的存取，抽象出来便于测试 */
interface PageSignatureRepository {
    fun all(): List<PageSignature>
    fun remove(sig: PageSignature)
    /** 应用显示名与图标；无法解析时返回 null */
    fun appLabel(packageName: String): Pair<String, Drawable?>?

    object Default : PageSignatureRepository {
        override fun all() = PageSignatureManager.getAll()
        override fun remove(sig: PageSignature) = PageSignatureManager.remove(sig.key())
        override fun appLabel(packageName: String) =
            getAppInfoFromPackageName(packageName)?.let { it.name to it.icon }
    }
}

/** 列表行展示数据 */
data class PageSignatureRow(
    val signature: PageSignature,
    val appName: String,
    val icon: Drawable?,
    val activity: String,
    val fingerprint: String?,
)

class PageSignaturesViewModel(
    private val repo: PageSignatureRepository = PageSignatureRepository.Default,
) : ViewModel() {

    var rows by mutableStateOf<List<PageSignatureRow>>(emptyList())
        private set

    /** 等待用户确认删除的条目；null 表示未弹出确认 */
    var pendingDelete by mutableStateOf<PageSignatureRow?>(null)
        private set

    init { refresh() }

    fun refresh() {
        rows = repo.all().map { sig ->
            val label = repo.appLabel(sig.packageName)
            PageSignatureRow(
                signature = sig,
                appName = label?.first ?: sig.packageName,
                icon = label?.second,
                activity = sig.activityName.ifBlank { "-" },
                fingerprint = sig.structureFingerprint.ifBlank { null },
            )
        }
    }

    fun requestDelete(row: PageSignatureRow) { pendingDelete = row }
    fun cancelDelete() { pendingDelete = null }

    fun confirmDelete() {
        val row = pendingDelete ?: return
        repo.remove(row.signature)
        pendingDelete = null
        refresh()
    }
}
