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

import android.content.ClipData
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.util.Base64
import android.view.View
import android.webkit.WebView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.core.content.FileProvider
import androidx.core.graphics.createBitmap
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.ankio.auto.R
import net.ankio.auto.http.api.AnalysisTaskAPI
import net.ankio.auto.http.api.BillAPI
import androidx.compose.ui.graphics.asAndroidBitmap
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.ui.screen.analysis.AnalysisDetailScreen
import net.ankio.auto.ui.screen.analysis.AnalysisDetailViewModel
import net.ankio.auto.ui.screen.analysis.ReportBranding
import net.ankio.auto.ui.utils.LoadingUtils
import net.ankio.auto.ui.utils.ToastUtils
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** AI 分析详情 —— nav_graph 宿主；截图分享依赖 WebView，留在宿主 */
class AnalysisDetailPage : ComposePage() {
    private val taskId get() = arguments?.getLong("task_id", -1) ?: -1
    private var webView: WebView? = null
    private var vm: AnalysisDetailViewModel? = null

    init {
        // 导出长图需在创建任何 WebView 前开启
        WebView.enableSlowWholeDocumentDraw()
    }

    @Composable
    override fun Content() {
        val model = viewModel<AnalysisDetailViewModel>(factory = viewModelFactory {
            initializer {
                AnalysisDetailViewModel(taskId, { AnalysisTaskAPI.getTaskById(it) }, { st, en, p ->
                    BillAPI.summary(st, en, p)?.let { com.google.gson.Gson().toJsonTree(it).asJsonObject }
                }) {
                    ReportBranding(appLogoBase64(), getString(R.string.app_name),
                        SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()))
                }.also { it.load() }
            }
        }).also { vm = it }
        LaunchedEffect(model.error) {
            model.error?.let { ToastUtils.error(getString(it)); navigateUp() }
        }
        AnalysisDetailScreen(model, onBack = ::navigateUp, onShare = ::share, configureWeb = { wv -> webView = wv },
            onShareImage = ::shareImage)
    }

    override fun onDestroy() { webView = null }

    private fun share() {
        val wv = webView ?: return
        val loading = LoadingUtils(requireActivity())
        lifecycleScope.launch {
            loading.show(getString(R.string.analysis_generating_image))
            runCatching {
                val w = wv.width.takeIf { it > 0 } ?: resources.displayMetrics.widthPixels
                @Suppress("DEPRECATION")
                val h = (wv.contentHeight * wv.scale).toInt().takeIf { it > 0 } ?: wv.height
                wv.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY))
                wv.layout(0, 0, w, h)
                val bmp = createBitmap(w, h).also { Canvas(it).apply { drawColor(Color.WHITE); wv.draw(this) } }
                val file = newShareFile()
                withContext(Dispatchers.IO) { file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
                shareFile(file)
            }.onFailure { Logger.e("Share failed", it) }
            loading.close()
        }
    }

    /** 原生报告：Compose 图层截取的整页长图 */
    private fun shareImage(img: androidx.compose.ui.graphics.ImageBitmap) {
        lifecycleScope.launch {
            runCatching {
                val bmp = img.asAndroidBitmap()
                val file = newShareFile()
                withContext(Dispatchers.IO) { file.outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } }
                shareFile(file)
            }.onFailure { Logger.e("Share failed", it); ToastUtils.error(getString(R.string.analysis_generating_image) + ": ${it.message}") }
        }
    }

    private fun newShareFile() = File(File(requireContext().cacheDir, "ai").apply { mkdirs() }, "analysis_${taskId}_${System.currentTimeMillis()}.png")

    private fun shareFile(file: File) {
        val uri = FileProvider.getUriForFile(requireContext(), "${requireContext().packageName}.provider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, "我的财务分析报告")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            clipData = ClipData.newRawUri("", uri)
        }
        startActivity(Intent.createChooser(intent, getString(R.string.analysis_share_title)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION))
    }

    private fun appLogoBase64(): String = runCatching {
        val d = requireContext().getDrawable(R.mipmap.ic_launcher) ?: return ""
        val bmp = createBitmap(d.intrinsicWidth, d.intrinsicHeight)
        Canvas(bmp).also { d.setBounds(0, 0, it.width, it.height); d.draw(it) }
        val os = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.PNG, 100, os)
        "data:image/png;base64," + Base64.encodeToString(os.toByteArray(), Base64.NO_WRAP)
    }.getOrDefault("")
}
