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
package net.ankio.auto.ui.dialog

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.apppick.AppClick
import net.ankio.auto.ui.screen.apppick.AppEntry
import net.ankio.auto.ui.screen.apppick.AppPicker
import net.ankio.auto.utils.CustomTabsHelper
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.utils.isAppInstalled

/** 记账应用选择弹窗（Compose 内容）；API 与旧版一致 */
class AppDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var onClose: (() -> Unit)? = null

    fun setOnClose(callback: () -> Unit) = apply { onClose = callback }

    @Composable
    override fun Content() {
        val apps = remember {
            AppAdapterManager.adapterList().map { AppEntry(it.pkg, it.name, it.desc, it.icon, it.link, ctx.isAppInstalled(it.pkg)) }
        }
        AppPicker(apps, PrefManager.bookApp) { click ->
            when (click) {
                is AppClick.OpenLink -> CustomTabsHelper.launchUrlOrCopy(click.url)
                is AppClick.Select -> { PrefManager.bookApp = click.pkg; dismiss() }
            }
        }
    }

    override fun dismiss() {
        super.dismiss()
        onClose?.invoke()
    }

    override fun onDialogDestroy() {
        super.onDialogDestroy()
        onClose = null
    }
}
