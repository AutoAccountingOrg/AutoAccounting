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

package net.ankio.auto.xposed.hooks.wechat.models

import net.ankio.auto.xposed.core.api.HookerClazz
import net.ankio.xposed.lib.dex.model.Clazz
import net.ankio.xposed.lib.dex.model.ClazzField
import net.ankio.xposed.lib.dex.model.ClazzMethod

class RemittanceModel {
    companion object : HookerClazz() {
        override var rule = Clazz(
            type = "class",
            name = this::class.java.name,
            nameRule = "com.tencent.mm.plugin.remittance.model.\\w+",

            methods = arrayListOf(

                ClazzMethod(
                    name = "onGYNetEnd",
                    returnType = "void",
                    parameters = arrayListOf(
                        ClazzField(
                            type = "int"
                        ),
                        ClazzField(
                            type = "java.lang.String"
                        ),
                        ClazzField(
                            type = "org.json.JSONObject"
                        ),
                    ),
                    strings = listOf(
                        "pay_time",
                        "trans_status_name",
                        "is_payer"
                    )

                )
            )
        )
    }
}