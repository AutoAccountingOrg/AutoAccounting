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

package net.ankio.auto.xposed.core.utils

import kotlinx.coroutines.withTimeoutOrNull
import net.ankio.auto.http.api.SettingAPI

private const val TIMEOUT_MS = 3000L

/**
 * 向记账服务读取用户设置；服务未启动、超时或值为空时返回 [def]。
 *
 * 与库的 `DataUtils` 不同：那个读的是目标应用本地的 SharedPreferences。
 */
suspend fun remoteSetting(key: String, def: String): String =
    withTimeoutOrNull(TIMEOUT_MS) { SettingAPI.get(key, def) }.orEmpty().ifEmpty { def }
