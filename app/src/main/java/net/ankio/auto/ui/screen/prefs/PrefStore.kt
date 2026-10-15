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

/** 设置读写抽象：生产实现映射到 PrefManager，测试用 [MapPrefStore] */
interface PrefStore {
    fun bool(key: String): Boolean
    fun setBool(key: String, v: Boolean)
    fun str(key: String): String
    fun setStr(key: String, v: String)
    fun int(key: String): Int = str(key).toIntOrNull() ?: 0
    fun setInt(key: String, v: Int) = setStr(key, v.toString())
}

open class MapPrefStore(val map: MutableMap<String, Any> = mutableMapOf()) : PrefStore {
    override fun bool(key: String) = map[key] as? Boolean ?: false
    override fun setBool(key: String, v: Boolean) { map[key] = v }
    override fun str(key: String) = map[key]?.toString() ?: ""
    override fun setStr(key: String, v: String) { map[key] = v }
    override fun int(key: String) = (map[key] as? Int) ?: str(key).toIntOrNull() ?: 0
    override fun setInt(key: String, v: Int) { map[key] = v }
}

/** 由 getter/setter 表构造的 PrefStore（把 when 映射集中成表） */
class TablePrefStore(
    private val bools: Map<String, Pair<() -> Boolean, (Boolean) -> Unit>> = emptyMap(),
    private val strs: Map<String, Pair<() -> String, (String) -> Unit>> = emptyMap(),
    private val ints: Map<String, Pair<() -> Int, (Int) -> Unit>> = emptyMap(),
) : PrefStore {
    override fun bool(key: String) = bools.getValue(key).first()
    override fun setBool(key: String, v: Boolean) = bools.getValue(key).second(v)
    override fun str(key: String) = strs.getValue(key).first()
    override fun setStr(key: String, v: String) = strs.getValue(key).second(v)
    override fun int(key: String) = ints.getValue(key).first()
    override fun setInt(key: String, v: Int) = ints.getValue(key).second(v)
}
