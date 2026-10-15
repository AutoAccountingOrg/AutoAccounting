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

package net.ankio.auto.ui.screen.about

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import net.ankio.auto.R

/** 关于页条目的动作类型 */
sealed interface AboutAction {
    data class Url(@param:StringRes val url: Int, val marksHelpRead: Boolean = false) : AboutAction
    data class Mail(@param:StringRes val uri: Int) : AboutAction
    data class Copy(@param:StringRes val text: Int) : AboutAction
}

data class AboutEntry(
    val key: String,
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
    @param:StringRes val summary: Int,
    val action: AboutAction,
)

data class AboutSection(@param:StringRes val title: Int, val entries: List<AboutEntry>)

/** 平台副作用，便于测试替换 */
interface AboutEffects {
    fun openUrl(url: String)
    fun sendMail(uri: String)
    fun copy(text: String)
    fun markHelpRead()
}

/** 关于页：静态条目 + 点击分发（无状态，故用普通类而非 ViewModel） */
class AboutController(private val str: (Int) -> String, private val fx: AboutEffects) {

    fun onClick(entry: AboutEntry) = when (val a = entry.action) {
        is AboutAction.Url -> { if (a.marksHelpRead) fx.markHelpRead(); fx.openUrl(str(a.url)) }
        is AboutAction.Mail -> fx.sendMail(str(a.uri))
        is AboutAction.Copy -> fx.copy(str(a.text))
    }

    companion object {
        private fun url(key: String, icon: Int, title: Int, u: Int, help: Boolean = false) =
            AboutEntry(key, icon, title, u, AboutAction.Url(u, help))

        val sections = listOf(
            AboutSection(R.string.setting_category_app_info, listOf(
                url("openSourceCode", R.drawable.ic_code, R.string.setting_open_source_code, R.string.setting_open_source_code_url),
                url("officialWebsite", R.drawable.ic_link, R.string.setting_official_website, R.string.setting_official_website_url, help = true),
                url("activationCode", R.drawable.ic_key, R.string.setting_activation_code, R.string.setting_activation_code_url),
                url("updateLog", R.drawable.ic_history, R.string.setting_update_log, R.string.setting_update_log_url),
            )),
            AboutSection(R.string.setting_category_community, listOf(
                url("forum", R.drawable.ic_support, R.string.setting_forum, R.string.setting_forum_url),
                url("qqGroup", R.drawable.ic_sms, R.string.setting_qq_group, R.string.setting_qq_group_url),
                url("telegram", R.drawable.ic_network, R.string.setting_telegram, R.string.setting_telegram_url),
            )),
            AboutSection(R.string.setting_category_author, listOf(
                url("authorBlog", R.drawable.ic_article, R.string.setting_author_blog, R.string.setting_author_blog_url),
                url("authorGithub", R.drawable.ic_code, R.string.setting_author_github, R.string.setting_author_github_url),
                AboutEntry("authorContact", R.drawable.ic_email, R.string.setting_author_contact, R.string.setting_author_contact_url,
                    AboutAction.Mail(R.string.setting_author_contact_url)),
                url("authorCoolapk", R.drawable.ic_apps, R.string.setting_author_coolapk, R.string.setting_author_coolapk_url),
                AboutEntry("authorWechat", R.drawable.ic_notifications, R.string.setting_author_wechat, R.string.setting_author_wechat_name,
                    AboutAction.Copy(R.string.setting_author_wechat_name)),
                url("authorBilibili", R.drawable.play_arrow, R.string.setting_author_bilibili, R.string.setting_author_bilibili_url),
            )),
        )
    }
}
