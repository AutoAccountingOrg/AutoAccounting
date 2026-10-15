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

import android.content.Context
import net.ankio.auto.R
import net.ankio.auto.util.LangList
import net.ankio.auto.utils.PrefManager
import rikka.html.text.HtmlCompat
import java.util.Locale

/** 系统设置 */
object SystemPrefs {

    /** 平台副作用 */
    interface Effects {
        fun applyLocale(tag: String)
        fun applyNightMode(mode: Int)
        fun recreate()
        fun clearDatabase()
    }

    fun store(): PrefStore = TablePrefStore(
        bools = mapOf(
            "followSystemAccent" to ({ PrefManager.followSystemAccent } to { v: Boolean -> PrefManager.followSystemAccent = v }),
            "blackDarkTheme" to ({ PrefManager.blackDarkTheme } to { v: Boolean -> PrefManager.blackDarkTheme = v }),
            "autoCheckAppUpdate" to ({ PrefManager.autoCheckAppUpdate } to { v: Boolean -> PrefManager.autoCheckAppUpdate = v }),
            "autoCheckRuleUpdate" to ({ PrefManager.autoCheckRuleUpdate } to { v: Boolean -> PrefManager.autoCheckRuleUpdate = v }),
            "debugMode" to ({ PrefManager.debugMode } to { v: Boolean -> PrefManager.debugMode = v }),
            "sendErrorReport" to ({ PrefManager.sendErrorReport } to { v: Boolean -> PrefManager.sendErrorReport = v }),
        ),
        strs = mapOf(
            "language" to ({ PrefManager.language } to { v: String -> PrefManager.language = v }),
            "themeColor" to ({ PrefManager.themeColor } to { v: String -> PrefManager.themeColor = v }),
            "darkTheme" to ({ PrefManager.darkTheme.toString() } to { v: String -> PrefManager.darkTheme = v.toIntOrNull() ?: -1 }),
            "appChannel" to ({ PrefManager.appChannel } to { v: String -> PrefManager.appChannel = v }),
        ),
    )

    fun languageOptions(ctx: Context): List<Pair<String, String>> = LangList.LOCALES.map { tag ->
        if (tag == "SYSTEM") ctx.getString(rikka.core.R.string.follow_system) to tag
        else {
            val l = Locale.forLanguageTag(tag)
            HtmlCompat.fromHtml(l.getDisplayName(l), HtmlCompat.FROM_HTML_MODE_LEGACY).toString() to tag
        }
    }

    fun controller(
        store: PrefStore,
        fx: Effects,
        languages: (Context) -> List<Pair<String, String>> = ::languageOptions,
    ): PrefsController {
        fun sw(key: String, icon: Int, title: Int, summary: Int?, after: (Boolean) -> Unit = {}) =
            SwitchPref(key, icon, title, summary, { store.bool(key) }, { store.setBool(key, it); after(it) })
        return PrefsController(listOf(
            PrefSection(R.string.setting_category_appearance, listOf(
                ChoicePref("language", R.drawable.setting2_icon_language, R.string.settings_language, languages,
                    { store.str("language") }, { v -> if (v != store.str("language")) { store.setStr("language", v); fx.applyLocale(v) } }),
                sw("followSystemAccent", R.drawable.setting2_icon_system_theme, R.string.settings_system_theme_color, R.string.settings_system_theme_color) { fx.recreate() },
                ChoicePref("themeColor", R.drawable.setting2_icon_theme, R.string.settings_theme_color, R.array.color_texts, R.array.color_values,
                    { store.str("themeColor") }, { store.setStr("themeColor", it); fx.recreate() },
                    enabled = { !store.bool("followSystemAccent") }),
                ChoicePref("darkTheme", R.drawable.setting2_icon_dark_theme, R.string.dark_theme, R.array.theme_texts, R.array.theme_values,
                    { store.str("darkTheme") }, { v ->
                        val changed = v != store.str("darkTheme")
                        store.setStr("darkTheme", v)
                        if (changed) fx.applyNightMode(v.toIntOrNull() ?: -1)
                    }),
                sw("blackDarkTheme", R.drawable.setting2_icon_dark_true_theme, R.string.settings_pure_black_dark_theme, R.string.settings_pure_black_dark_theme_summary) { fx.recreate() },
            )),
            PrefSection(R.string.setting_category_update, listOf(
                sw("autoCheckAppUpdate", R.drawable.setting2_icon_update, R.string.setting_auto_check_app_update, R.string.setting_auto_check_app_update_summary),
                sw("autoCheckRuleUpdate", R.drawable.setting2_icon_rule, R.string.setting_auto_check_rule_update, R.string.setting_auto_check_rule_update_summary),
                ChoicePref("appChannel", R.drawable.setting2_icon_update_channel, R.string.setting_app_channel,
                    R.array.update_channel_texts, R.array.update_channel_values, { store.str("appChannel") }, { store.setStr("appChannel", it) }),
            )),
            PrefSection(R.string.setting_category_advanced_features_settings, listOf(
                sw("debugMode", R.drawable.setting2_icon_debug, R.string.setting_debug_mode, R.string.setting_debug_mode_summary),
                sw("sendErrorReport", R.drawable.setting2_icon_anonymous, R.string.setting_send_error_report, R.string.setting_send_error_report_summary),
                ClickPref("clearDatabase", R.drawable.icon_delete, R.string.setting_clear_database,
                    { it.getString(R.string.clear_db_desc) }, fx::clearDatabase),
            )),
        ))
    }
}
