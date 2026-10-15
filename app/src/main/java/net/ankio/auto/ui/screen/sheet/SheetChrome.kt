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
package net.ankio.auto.ui.screen.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

const val SHEET_CHROME_TAG = "sheet_chrome"

/**
 * 弹窗外观：
 * - [round]：四周留 20dp 的悬浮圆角卡片（底部再让出导航栏）
 * - 否则：贴底、仅顶部圆角，内容区让出导航栏
 */
@Composable
fun SheetChrome(round: Boolean, navBarPx: Int, background: Color, content: @Composable () -> Unit) {
    val navBar = with(LocalDensity.current) { navBarPx.toDp() }
    val radius = 24.dp
    val shape = if (round) RoundedCornerShape(radius) else RoundedCornerShape(topStart = radius, topEnd = radius)
    val outer = if (round) Modifier.padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = 20.dp + navBar) else Modifier
    Column(
        outer.testTag(SHEET_CHROME_TAG).fillMaxWidth().clip(shape)
            .background(background)
            .padding(bottom = if (round) 0.dp else navBar)
            .padding(24.dp),
    ) { content() }
}
