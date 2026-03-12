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

import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.ViewModel
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.adapter.IAppAdapter
import net.ankio.auto.utils.PrefManager

/** 记账应用选择页 ViewModel */
class AppViewModel : ViewModel() {

    /** 应用列表（静态，从 AdapterManager 获取） */
    val apps: List<IAppAdapter> = AppAdapterManager.adapterList()

    /** 当前选中索引，从 PrefManager 恢复 */
    val selectedIndexState = mutableIntStateOf(
        AppAdapterManager.adapterList().indexOfFirst { it.pkg == PrefManager.bookApp }
            .takeIf { it >= 0 } ?: 0
    )

    /** 选择应用并持久化 */
    fun selectApp(index: Int) {
        selectedIndexState.intValue = index
        PrefManager.bookApp = apps[index].pkg
    }
}
