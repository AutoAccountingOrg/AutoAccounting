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

package net.ankio.auto.ui.activity

import android.os.Bundle
import androidx.compose.runtime.Composable
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.service.CoreService
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.api.BaseComposeActivity
import net.ankio.auto.ui.screen.intro.IntroScreen

/**
 * 应用主入口 Activity。
 *
 * 负责：
 * - 在非 Xposed 工作模式下启动核心服务 CoreService。
 * - 展示引导流程，引导完成后跳转到 HomeActivity。
 */
class MainActivity : BaseComposeActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (WorkMode.isOcrOrLSPatch()) CoreService.start(this, intent)
    }

    @Composable
    override fun Content() {
        IntroScreen(
            onIntroCompleted = {
                Logger.d("Intro completed, start HomeActivity")
                start<HomeActivity>(finishCurrent = true)
            }
        )
    }
}
