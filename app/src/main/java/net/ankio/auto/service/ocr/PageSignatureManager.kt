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

package net.ankio.auto.service.ocr

import net.ankio.auto.utils.PrefManager
import org.json.JSONArray

/**
 * 页面特征管理器
 *
 * 存储和匹配截图时采集的页面签名。
 */
object PageSignatureManager {

    /**
     * 获取所有已记住的页面签名
     */
    fun getAll(): List<PageSignature> {
        val raw = PrefManager.pageSignatures
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i ->
                arr.optJSONObject(i)?.let { PageSignature.fromJson(it) }
            }
        }.getOrElse { emptyList() }
    }

    /**
     * 添加页面签名
     */
    fun add(sig: PageSignature) {
        val list = getAll().toMutableList()
        list.removeAll { it.key() == sig.key() }
        list.add(sig)
        save(list)
    }

    /**
     * 移除指定 key 的签名
     */
    fun remove(key: String) {
        val list = getAll().filter { it.key() != key }.toMutableList()
        save(list)
    }

    /**
     * 匹配条件：包名 + activity + 结构指纹
     * 签名中 structureFingerprint 为空时退化为 pkg+activity 匹配（兼容旧数据）
     */
    internal fun matches(
        page: PageSignature,
        signatures: List<PageSignature> = getAll(),
    ): Boolean = page.isValid() && signatures.any { sig ->
        sig.isValid() && sig.packageName == page.packageName &&
                sig.activityName == page.activityName &&
                (sig.structureFingerprint.isBlank() || sig.structureFingerprint == page.structureFingerprint)
    }

    private fun save(list: List<PageSignature>) {
        val arr = JSONArray()
        list.forEach { arr.put(it.toJson()) }
        PrefManager.pageSignatures = arr.toString()
    }
}
