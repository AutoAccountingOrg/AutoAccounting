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

package net.ankio.auto.ui.fragment

import android.webkit.ConsoleMessage
import android.webkit.WebChromeClient
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.gson.Gson
import net.ankio.auto.R
import net.ankio.auto.ai.RegexRuleTool
import net.ankio.auto.http.api.JsAPI
import net.ankio.auto.http.api.RuleManageAPI
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.ui.dialog.BottomSheetDialogBuilder
import net.ankio.auto.ui.screen.ruleedit.RuleEditAction
import net.ankio.auto.ui.screen.ruleedit.RuleEditEvent
import net.ankio.auto.ui.screen.ruleedit.RuleEditRepository
import net.ankio.auto.ui.screen.ruleedit.RuleEditV3Screen
import net.ankio.auto.ui.screen.ruleedit.RuleEditV3ViewModel
import net.ankio.auto.ui.screen.ruleedit.RuleJsBuilder
import net.ankio.auto.ui.utils.ToastUtils
import org.ezbook.server.db.model.AppDataModel
import org.ezbook.server.db.model.RuleModel
import org.ezbook.server.tools.DataConvert

/** 规则编辑（V3，WebView 表单）—— nav_graph 宿主 */
class RuleEditV3Fragment : ComposePage() {
    private val mainHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var webView: WebView? = null

    private object Repo : RuleEditRepository {
        override suspend fun save(rule: RuleModel) { if (rule.id > 0) RuleManageAPI.update(rule) else RuleManageAPI.add(rule) }
        override suspend fun run(js: String) = JsAPI.run(js)
        override suspend fun aiRegex(testData: String, existingRegex: String) = RegexRuleTool.generateRegexRule(testData, existingRegex)
    }

    private fun initialRule(): RuleModel? {
        val args = arguments ?: return null
        args.getString("rule")?.let { return Gson().fromJson(it, RuleModel::class.java) }
        args.getString("data")?.let {
            val appData = Gson().fromJson(it, AppDataModel::class.java)
            return RuleJsBuilder.newRule(appData, DataConvert.convert(appData.data))
        }
        return null
    }

    private fun handle(e: RuleEditEvent) {
        when (e) {
            is RuleEditEvent.Toast -> {
                val msg = if (e.arg != null) getString(e.res, e.arg) else getString(e.res)
                if (e.error) ToastUtils.error(msg) else ToastUtils.info(msg)
            }
            is RuleEditEvent.Result -> BaseSheetDialog.create<BottomSheetDialogBuilder>(requireContext())
                .setTitle(getString(R.string.js_execution_result)).setMessage(e.text)
                .setPositiveButton(getString(R.string.ok)) { _, _ -> }.show()
            RuleEditEvent.Saved -> navigateUp()
        }
    }

    @Composable
    override fun Content() {
        val rule = remember { initialRule() }
        if (rule == null) { androidx.compose.runtime.LaunchedEffect(Unit) { navigateUp() }; return }
        val vm = viewModel<RuleEditV3ViewModel>(factory = viewModelFactory {
            initializer { RuleEditV3ViewModel(rule, Repo) { e -> mainHandler.post { if (activity != null) handle(e) } } }
        })
        RuleEditV3Screen(vm, onBack = ::navigateUp, onAction = { action ->
            webView?.evaluateJavascript("getFormData()") { raw ->
                when (action) {
                    RuleEditAction.RUN -> vm.test(raw)
                    RuleEditAction.SAVE -> vm.save(raw)
                    RuleEditAction.AI -> vm.ai(raw)
                }
            }
        }, configureWeb = { wv ->
            webView = wv
            wv.settings.mediaPlaybackRequiresUserGesture = false
            wv.webChromeClient = object : WebChromeClient() {
                override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                    val msg = "[WebView-JS] [${m.sourceId()}:${m.lineNumber()}] ${m.message()}"
                    when (m.messageLevel()) {
                        ConsoleMessage.MessageLevel.ERROR -> Logger.e(msg)
                        ConsoleMessage.MessageLevel.WARNING -> Logger.w(msg)
                        ConsoleMessage.MessageLevel.TIP, ConsoleMessage.MessageLevel.LOG -> Logger.i(msg)
                        else -> Logger.d(msg)
                    }
                    return true
                }
            }
        })
    }

    override fun onDestroy() { webView = null; mainHandler.removeCallbacksAndMessages(null) }
}
