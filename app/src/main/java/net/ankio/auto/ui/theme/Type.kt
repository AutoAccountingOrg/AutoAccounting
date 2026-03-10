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

package net.ankio.auto.ui.theme

import androidx.compose.material3.Typography

/**
 * Compose 排版定义。
 *
 * 当前项目没有独立维护一套 XML 字体族或文本尺寸主题资源，
 * 现有布局大多直接使用 Material 3 的 textAppearance。
 * 所以这里先复用 Material 3 默认排版，避免平白制造第二套排版系统。
 *
 * 如果后续项目真正引入了自定义字体或文本 token，
 * 再只在这里扩展，不去污染业务代码。
 */
val AppTypography = Typography()
