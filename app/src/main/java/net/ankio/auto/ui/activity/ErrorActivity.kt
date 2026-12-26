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

package net.ankio.auto.ui.activity

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import net.ankio.auto.R
import net.ankio.auto.ui.screen.error.ErrorScreen
import net.ankio.auto.ui.screen.error.errorSummary
import net.ankio.auto.utils.SystemUtils
import net.ankio.theme.AutoTheme
import net.ankio.theme.compat.ThemeSurface
import net.ankio.auto.storage.Logger

/** 崩溃兜底页：展示错误摘要与完整堆栈，可一键重启 */
class ErrorActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val detail = intent?.getStringExtra("msg") ?: getString(R.string.unknown_error)
        val summary = errorSummary(detail, getString(R.string.unknown_error))
        Logger.e("ErrorActivity shows error page", Exception(summary))
        setContent {
            AutoTheme { ThemeSurface { ErrorScreen(summary, detail, onRestart = SystemUtils::restart) } }
        }
    }
}
