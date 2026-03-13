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

package net.ankio.auto.ui.utils

import android.app.Application
import android.view.Gravity
import net.ankio.auto.autoApp
import net.ankio.auto.utils.PrefManager
import net.ankio.theme.toast.ThemeToast

/** Toast 工具，委托给 ThemeToast，支持 PrefManager 位置配置 */
object ToastUtils {

    fun init(application: Application) {
        ThemeToast.init(application)
    }

    fun info(resId: Int) = info(autoApp.getString(resId))
    fun error(resId: Int) = error(autoApp.getString(resId))
    fun warn(resId: Int) = warn(autoApp.getString(resId))

    fun info(msg: String) {
        ThemeToast.show(msg, ThemeToast.Style.Info, config())
    }

    fun warn(msg: String) {
        ThemeToast.show(msg, ThemeToast.Style.Warning, config())
    }

    fun error(msg: String) {
        ThemeToast.show(msg, ThemeToast.Style.Error, config())
    }

    /** 供 RepeatToast 等使用，返回 Gravity 值 */
    fun position(): Int = when (PrefManager.toastPosition) {
        "top" -> Gravity.TOP
        "center" -> Gravity.CENTER
        else -> Gravity.BOTTOM
    }

    private fun config() = ThemeToast.Config.fromPosition(PrefManager.toastPosition)
}