/*
 * Copyright (C) 2024 ankio(ankio@ankio.net)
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

package net.ankio.auto.xposed.core.api

import net.ankio.auto.xposed.core.logger.XposedLogger
import net.ankio.auto.xposed.core.utils.AnalysisUtils
import org.ezbook.server.constant.DataType
import org.ezbook.server.log.ILogger

/** 自动记账的功能 Hook：在库的基类上加日志和数据上报。 */
abstract class PartHooker : net.ankio.xposed.lib.hook.api.PartHooker(), ILogger by XposedLogger {

    fun analysisData(type: DataType, data: String) {
        AnalysisUtils.analysisData(manifest.packageName, type, data)
    }
}
