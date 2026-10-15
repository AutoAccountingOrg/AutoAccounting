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
import androidx.fragment.app.Fragment

/** 页面导航入口；目的地以 nav id（R.id.xxxFragment）标识。 */
interface AppNavigator {
    fun navigate(dest: Int, args: Bundle? = null)
    fun back()
}

/** 承载 [AppNavigator] 的 Activity */
interface AppNavigatorOwner {
    val navigator: AppNavigator
}

/** Fragment 内获取导航器（替代 findNavController） */
fun Fragment.appNav(): AppNavigator = (requireActivity() as AppNavigatorOwner).navigator
