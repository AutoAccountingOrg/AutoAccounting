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

import android.net.Uri
import android.os.Bundle
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.fragment.findNavController
import com.google.gson.Gson
import kotlinx.coroutines.launch
import net.ankio.auto.BuildConfig
import net.ankio.auto.R
import net.ankio.auto.http.Pastebin
import net.ankio.auto.http.api.AppDataAPI
import net.ankio.auto.http.api.JsAPI
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposeFragment
import net.ankio.auto.ui.dialog.BillEditorDialog
import net.ankio.auto.ui.dialog.BottomSheetDialogBuilder
import net.ankio.auto.ui.dialog.DataEditorDialog
import net.ankio.auto.ui.dialog.EditorDialogBuilder
import net.ankio.auto.ui.screen.data.AppLabel
import net.ankio.auto.ui.screen.data.DataActions
import net.ankio.auto.ui.screen.data.DataRepository
import net.ankio.auto.ui.screen.data.DataScreen
import net.ankio.auto.ui.screen.data.DataViewModel
import net.ankio.auto.ui.screen.data.ruleBugIssue
import net.ankio.auto.ui.screen.data.ruleHelpIssue
import net.ankio.auto.ui.utils.LoadingUtils
import net.ankio.auto.ui.utils.ToastUtils
import net.ankio.auto.ui.utils.load
import net.ankio.auto.utils.CustomTabsHelper
import net.ankio.auto.utils.PrefManager
import net.ankio.auto.utils.SystemUtils
import net.ankio.auto.utils.getAppInfoFromPackageName
import org.ezbook.server.db.model.AppDataModel

/** 数据页 —— nav_graph 宿主；对话框沿用旧实现，待对话框迁移 */
class DataFragment : ComposeFragment(), DataActions {
    companion object {
        private const val GITHUB_ISSUE_URL = "https://github.com/AutoAccountingOrg/AutoRuleSubmit/issues"
    }

    private object Repo : DataRepository {
        override suspend fun list(app: String, type: String, match: Boolean?, page: Int, limit: Int, search: String) =
            AppDataAPI.list(app, type, match, page, limit, search)
        override suspend fun apps(): Map<String, String> =
            AppDataAPI.apps().keySet().mapNotNull { pkg -> getAppInfoFromPackageName(pkg)?.let { pkg to it.name } }.toMap()
        override suspend fun delete(id: Long) { AppDataAPI.delete(id) }
        override suspend fun clear() { AppDataAPI.clear() }
    }

    private val labels = HashMap<String, AppLabel?>()
    private fun label(pkg: String): AppLabel? = labels.getOrPut(pkg) {
        runCatching { getAppInfoFromPackageName(pkg)?.let { AppLabel(it.name, it.icon?.toBitmap(96, 96)?.asImageBitmap()) } }.getOrNull()
    }

    @Composable
    override fun Content() {
        val vm = viewModel<DataViewModel>(factory = viewModelFactory { initializer { DataViewModel(Repo) } })
        DataScreen(vm, this, ::label, onBack = null)
    }

    override fun test(item: AppDataModel) {
        lifecycleScope.launch {
            val loading = LoadingUtils(requireContext())
            loading.show(R.string.rule_testing)
            val input = if (PrefManager.aiVisionRecognition && item.image.isNotBlank()) item.image else item.data
            val result = JsAPI.analysis(item.type, input, item.app, fromAppData = true, manual = true)
            result.data?.let {
                BaseSheetDialog.create<BillEditorDialog>(requireContext())
                    .setBillInfo(it.parentInfoModel ?: it.billInfoModel)
                    .setOnConfirm { }.setOnCancel { _ -> }.show()
            } ?: ToastUtils.error(getString(R.string.no_rule_hint))
            loading.close()
        }
    }

    override fun content(item: AppDataModel) {
        BaseSheetDialog.create<BottomSheetDialogBuilder>(requireContext())
            .setTitle(getString(R.string.content_title))
            .setMessage(item.data)
            .setNegativeButton(getString(R.string.cancel_msg)) { _, _ -> }
            .setPositiveButton(getString(R.string.copy)) { _, _ ->
                SystemUtils.copyToClipboard(item.data)
                ToastUtils.info(R.string.copy_command_success)
            }.show()
    }

    override fun image(item: AppDataModel) {
        val iv = com.google.android.material.imageview.ShapeableImageView(requireContext()).apply {
            layoutParams = android.widget.FrameLayout.LayoutParams(-1, -2)
            maxHeight = resources.getDimensionPixelSize(R.dimen.image_preview_max_height)
            adjustViewBounds = true
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
        }
        iv.load(item.image)
        BaseSheetDialog.create<BottomSheetDialogBuilder>(requireContext())
            .setTitle(getString(R.string.image_preview_title))
            .addCustomView(iv)
            .setNegativeButton(getString(R.string.cancel_msg)) { _, _ -> }.show()
    }

    override fun createRule(item: AppDataModel) {
        findNavController().navigate(R.id.RuleEditV3Fragment, Bundle().apply { putString("data", Gson().toJson(item)) })
    }

    override fun upload(item: AppDataModel) {
        BaseSheetDialog.create<DataEditorDialog>(requireContext())
            .setData(item.data)
            .setOnConfirm { result ->
                if (!item.hasValidMatch() || item.isAiGeneratedRule()) {
                    submit(result) { url, timeout -> ruleHelpIssue(item, BuildConfig.VERSION_NAME, PrefManager.ruleVersion, url, timeout) }
                } else {
                    BaseSheetDialog.create<EditorDialogBuilder>(requireContext())
                        .setTitleInt(R.string.rule_issue).setMessage("")
                        .setEditorPositiveButton(R.string.btn_confirm) { desc ->
                            submit(result) { url, timeout -> ruleBugIssue(item, BuildConfig.VERSION_NAME, url, timeout, desc) }
                        }
                        .setNegativeButton(R.string.btn_cancel) { _, _ -> }.show()
                }
            }.show()
    }

    private fun submit(data: String, build: (String, String) -> Pair<String, String>) {
        lifecycleScope.launch {
            val loading = LoadingUtils(requireContext())
            loading.show(R.string.upload_waiting)
            runCatching {
                val (url, timeout) = Pastebin.add(data).getOrThrow()
                val (title, body) = build(url, timeout)
                CustomTabsHelper.launchUrl("$GITHUB_ISSUE_URL/new?title=${Uri.encode(title)}&body=${Uri.encode(body)}".toUri())
            }.onFailure { Logger.e("upload failed", it); ToastUtils.error(it.message ?: "") }
            loading.close()
        }
    }
}
