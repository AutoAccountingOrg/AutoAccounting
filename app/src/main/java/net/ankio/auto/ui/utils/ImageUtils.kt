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

import androidx.core.content.ContextCompat
import net.ankio.auto.ui.theme.DynamicColors as ThemeColor
import net.ankio.auto.autoApp

/**
 * 颜色资源扩展（图片加载已统一改用 Compose + Coil）
 */

// ================================
// 主题和资源扩展函数（来自ResUtils.kt）
// ================================

/**
 * 将Material Design颜色属性转换为当前主题下的实际颜色值
 * @return 当前主题下的颜色值
 */
fun Int.toThemeColor(): Int = ThemeColor.resolve(this)

fun Int.resToColor(): Int = ContextCompat.getColor(autoApp, this)
