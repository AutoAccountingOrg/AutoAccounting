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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import net.ankio.auto.R
import net.ankio.auto.http.api.TagAPI
import net.ankio.auto.ui.api.ComposeSheetDialog
import net.ankio.auto.ui.screen.tagselect.TagSelector
import net.ankio.auto.ui.screen.tagselect.TagSelectorState
import net.ankio.auto.ui.utils.ToastUtils

/** 标签选择弹窗（Compose 内容）；API 与旧版一致 */
class TagSelectorDialog internal constructor(context: Context) : ComposeSheetDialog(context) {
    private var initial: List<String> = emptyList()
    private var callback: ((List<String>) -> Unit)? = null

    fun setSelectedTags(tags: List<String>) = apply { initial = tags }
    fun setCallback(callback: (List<String>) -> Unit) = apply { this.callback = callback }

    @Composable
    override fun Content() {
        val state = remember {
            TagSelectorState(initial, { TagAPI.all() }) { n ->
                ToastUtils.info(ctx.resources.getQuantityString(R.plurals.bill_tag_limit, n, n))
            }
        }
        LaunchedEffect(state) { state.refresh() }
        TagSelector(state) { callback?.invoke(it); dismiss() }
    }
}
