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
package net.ankio.auto.ui.nav

import android.os.Bundle
import androidx.navigation.NavController

/** 基于 Navigation Compose 的 [AppNavigator]；参数 Bundle 存于目标条目的 SavedStateHandle */
class ComposeNavigator(private val controller: () -> NavController?) : AppNavigator {
    private var counter = 0

    override fun navigate(dest: Int, args: Bundle?) {
        val nav = controller() ?: return
        nav.navigate(NavRegistry.route(dest, ++counter))
        nav.currentBackStackEntry?.savedStateHandle?.set(NavRegistry.ARGS_KEY, args ?: Bundle())
    }

    override fun back() {
        controller()?.popBackStack()
    }
}
