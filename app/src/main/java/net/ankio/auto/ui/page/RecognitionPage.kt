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

package net.ankio.auto.ui.page

import androidx.compose.runtime.Composable
import net.ankio.auto.R
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.ui.screen.setting.RecognitionEntry
import net.ankio.auto.ui.screen.setting.RecognitionScreen

/** 设置 › 识别与规则 —— nav 宿主 */
class RecognitionPage : ComposePage() {
    @Composable
    override fun Content() {
        RecognitionScreen(onBack = ::navigateUp) { e ->
            appNav().navigate(
                when (e) {
                    RecognitionEntry.Data -> R.id.dataPage
                    RecognitionEntry.Rules -> R.id.rulePage
                    RecognitionEntry.Mapping -> R.id.mappingPage
                },
            )
        }
    }
}
