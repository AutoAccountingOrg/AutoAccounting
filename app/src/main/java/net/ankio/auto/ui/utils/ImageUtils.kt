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

import android.widget.ImageView
import androidx.core.content.ContextCompat
import com.bumptech.glide.Glide
import net.ankio.auto.ui.theme.DynamicColors as ThemeColor
import net.ankio.auto.autoApp

/**
 * 资源工具类，提供各种图标和图片的加载功能
 * 基于Glide实现，支持base64和网络图片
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

// ================================
// 图片加载扩展函数
// ================================

/**
 * 给任意 ImageView 加载图片。
 *
 * @param src  图片源：可为 data:image;base64、http/https URL，或 null/空串
 * @param defaultResId 占位 & 错误图资源 id
 */
fun ImageView.load(
    src: String?,
    defaultResId: Int? = null,
) {

    var glide = Glide.with(this)
        .load(
            when {
                src.isNullOrBlank() -> defaultResId          // 空串直接用占位图
                else -> src                   // 普通 URL
            }
        )
        .error(defaultResId)
    if (defaultResId != null) {
        glide = glide.fallback(defaultResId)
    }
    glide.into(this)
}
