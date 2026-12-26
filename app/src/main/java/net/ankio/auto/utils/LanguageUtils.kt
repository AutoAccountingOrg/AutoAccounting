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

package net.ankio.auto.utils

import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.core.os.ConfigurationCompat
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.storage.Logger
import org.ezbook.server.constant.Setting
import java.util.Locale

object LanguageUtils {
    fun initAppLanguage(context: Context): Context = wrap(context, getAppLang())

    /** 返回应用了 [language] 的上下文（"SYSTEM" 跟随系统） */
    fun wrap(context: Context, language: String): Context {
        val locale = getLocale(language)
        Logger.i("App Language: $language => ${locale.language}")
        Locale.setDefault(locale)
        return updateResourcesLocale(context, locale)
    }

    fun getAppLang(): String {
        return PrefManager.language
    }

    fun setAppLanguage(language: String) {
        PrefManager.language = language
    }

    internal fun getLocale(language: String): Locale {
        return if (language == "SYSTEM") getSystemLocale() else Locale.forLanguageTag(language)
    }

    private fun updateResourcesLocale(
        context: Context,
        locale: Locale,
    ): Context {
        val configuration = Configuration(context.resources.configuration)
        configuration.setLocale(locale)
        return context.createConfigurationContext(configuration)
    }

    private fun getSystemLocale(): Locale {
        return ConfigurationCompat.getLocales(Resources.getSystem().configuration).get(0)
            ?: Locale.CHINA
    }
}
