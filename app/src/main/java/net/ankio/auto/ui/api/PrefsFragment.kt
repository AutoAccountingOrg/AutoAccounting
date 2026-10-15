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

package net.ankio.auto.ui.api

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import net.ankio.auto.ui.screen.prefs.PrefsController
import net.ankio.auto.ui.screen.prefs.PrefsScreen

/** 设置页宿主：子类只需提供标题与 [PrefsController]（替代 BasePreferenceFragment） */
abstract class PrefsFragment : ComposeFragment() {

    @get:StringRes
    protected abstract val titleRes: Int

    protected abstract fun createController(): PrefsController

    protected val controller: PrefsController by lazy { createController() }

    override fun onResume() {
        super.onResume()
        controller.invalidate()
    }

    @Composable
    override fun Content() {
        PrefsScreen(getString(titleRes), controller, onBack = ::navigateUp) { Header() }
    }

    /** 列表顶部的额外内容（可选） */
    @Composable
    protected open fun Header() {}
}
