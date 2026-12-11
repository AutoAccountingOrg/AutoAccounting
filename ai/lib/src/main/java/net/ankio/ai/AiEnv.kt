/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-3.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package net.ankio.ai

import android.util.Log

/** 宿主在启动时注入的环境信息（User-Agent 版本号、日志 TAG 等）。 */
object AiEnv {
    /** 宿主应用版本，用于 User-Agent；0 表示未注入。 */
    var versionCode: Int = 0
}

/** 统一日志出口：provider 内部诊断日志转发到宿主日志实现。 */
object AiLog {
    private const val TAG = "AnkioAi"

    fun d(message: String) = Log.d(TAG, message)

    fun e(message: String, throwable: Throwable? = null) = Log.e(TAG, message, throwable)
}

/**
 * [runCatching] 的取消友好版本：[kotlinx.coroutines.CancellationException] 重新抛出，
 * 其余异常转为 [Result.failure]。
 */
inline fun <T> aiRunCatching(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (e: kotlinx.coroutines.CancellationException) {
        throw e
    } catch (e: Throwable) {
        Result.failure(e)
    }
