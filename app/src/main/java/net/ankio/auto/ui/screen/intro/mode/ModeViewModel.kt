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

package net.ankio.auto.ui.screen.intro.mode

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.lifecycle.ViewModel
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.service.CoreService
import net.ankio.auto.utils.PrefManager

/** 工作模式顺序，与原版 XML 一致 */
private val modeOrder = listOf(WorkMode.Xposed, WorkMode.LSPatch, WorkMode.Ocr)

/** 工作模式选择页 ViewModel：选择逻辑与切换时停止服务均由 VM 处理 */
class ModeViewModel : ViewModel() {

    val selectedIndexState = mutableIntStateOf(
        modeOrder.indexOf(PrefManager.workMode).takeIf { it >= 0 } ?: 0
    )

    /** 选择模式并持久化，切换时停止后台服务 */
    fun onModeSelect(context: Context, index: Int) {
        selectMode(index)
        CoreService.stop(context)
    }

    fun selectMode(index: Int) {
        selectedIndexState.intValue = index
        PrefManager.workMode = modeOrder[index]
    }
}
