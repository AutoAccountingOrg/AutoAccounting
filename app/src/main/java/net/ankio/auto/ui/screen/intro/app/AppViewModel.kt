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

package net.ankio.auto.ui.screen.intro.app

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.ViewModel
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.adapter.IAppAdapter
import net.ankio.auto.utils.CustomTabsHelper
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.utils.isAppInstalled
import androidx.core.net.toUri

/** 记账应用选择页 ViewModel：应用列表、选择、点击打开链接均由 VM 处理 */
class AppViewModel : ViewModel() {

    val apps: List<IAppAdapter> = AppAdapterManager.adapterList()

    val selectedIndexState = mutableIntStateOf(
        AppAdapterManager.adapterList().indexOfFirst { it.pkg == PrefManager.bookApp }
            .takeIf { it >= 0 } ?: 0
    )

    /** 选择应用并持久化 */
    fun selectApp(index: Int) {
        selectedIndexState.intValue = index
        PrefManager.bookApp = apps[index].pkg
    }

    /** 点击卡片：已选中则尝试打开未安装应用的官网，否则选中 */
    fun onCardClick(context: Context, index: Int) {
        if (selectedIndexState.intValue == index) {
            val app = apps[index]
            if (!context.isAppInstalled(app.pkg) && app.link.isNotEmpty()) {
                CustomTabsHelper.launchUrl(context, app.link.toUri())
            }
        } else {
            selectApp(index)
        }
    }
}
