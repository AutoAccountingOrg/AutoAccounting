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

import net.ankio.auto.ui.screen.home.home.HomeSection
import androidx.compose.ui.res.stringResource
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.core.graphics.drawable.toBitmap
import androidx.core.net.toUri
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.google.gson.Gson
import net.ankio.auto.BuildConfig
import net.ankio.auto.R
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.http.LocalNetwork
import net.ankio.auto.ui.activity.MainActivity
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.api.ComposePage
import net.ankio.auto.ui.dialog.AppDialog
import net.ankio.auto.ui.dialog.BookSelectorDialog
import net.ankio.auto.ui.screen.home.home.HomeEnv
import net.ankio.auto.ui.screen.home.home.HomePage
import net.ankio.auto.ui.screen.home.home.HomeViewModel
import net.ankio.auto.ui.screen.home.home.cards.book.BookAppCard
import net.ankio.auto.ui.screen.home.home.cards.book.HomeQuickGrid
import net.ankio.auto.ui.screen.home.home.cards.book.HomeAction
import net.ankio.auto.ui.screen.home.home.cards.book.homeActions
import net.ankio.auto.ui.screen.home.home.cards.month.MonthlyCardContent
import net.ankio.auto.ui.screen.home.home.cards.status.StatusCardContent
import net.ankio.auto.ui.screen.home.home.cards.status.StatusCardViewModel
import net.ankio.auto.ui.utils.AppUtils
import net.ankio.auto.utils.CustomTabsHelper
import net.ankio.auto.utils.PrefManager

/** 首页 —— nav_graph 宿主 */
class HomeTabPage : ComposePage() {
    private var vm: HomeViewModel? = null
    private var resumeTick by mutableIntStateOf(0)

    private object Env : HomeEnv {
        override val appVersion get() = BuildConfig.VERSION_NAME
        override var lastCanaryWarningVersion by PrefManager::lastCanaryWarningVersion
        override var helpDocumentationOpened by PrefManager::helpDocumentationOpened
        override var debugMode by PrefManager::debugMode
        override val skipServerCheck get() = WorkMode.isOcrOrLSPatch()
        override suspend fun serverVersion(): Result<String?> = LocalNetwork.get<String>("/").map { it.data }
    }

    override fun onResume() {
        super.onResume()
        vm?.onResume()
        resumeTick++
    }

    @Composable
    override fun Content() {
        val viewModel = viewModel<HomeViewModel>(viewModelStoreOwner = requireActivity(), factory = viewModelFactory { initializer { HomeViewModel(Env) } })
            .also { if (vm == null) { vm = it; it.onResume() } }
        val nav = appNav()
        HomePage(
            viewModel,
            onExplore = {
                PrefManager.introIndex = 0
                startActivity(Intent(requireContext(), MainActivity::class.java))
                requireActivity().finish()
            },
            onLog = { nav.navigate(R.id.logPage) },
            onOpenHelpDoc = { CustomTabsHelper.launchUrl(requireActivity(), getString(R.string.setting_official_website_url).toUri()) },
        ) {
            val ctx = LocalContext.current
            val statusVm = viewModel<StatusCardViewModel>()
            LaunchedEffect(resumeTick) { statusVm.refresh(ctx) }
            StatusCardContent(statusVm,
                onCheckAppUpdate = { statusVm.checkAppUpdate(ctx, true) },
                onCheckRuleUpdate = { statusVm.checkRuleUpdate(ctx, true) })
            HomeSection(stringResource(R.string.home_section_month)) {
                MonthlyCardContent(
                    onNavigateToAiSummary = { nav.navigate(R.id.aiSummaryPage) },
                    onNavigateToStatistics = { nav.navigate(R.id.statisticPage) },
                )
            }
            val tick = resumeTick
            val recent by androidx.compose.runtime.produceState<List<org.ezbook.server.db.model.BillInfoModel>?>(null, tick) {
                val cal = java.util.Calendar.getInstance()
                value = net.ankio.auto.ui.screen.home.home.cards.recent.recentBills(
                    runCatching {
                        net.ankio.auto.ui.screen.bill.BillRepository.Default.grouped(
                            net.ankio.auto.ui.screen.bill.billStates(null),
                            cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1, "",
                        )
                    }.getOrDefault(emptyList()),
                )
            }
            val adapter = remember(tick) { AppAdapterManager.adapter() }
            val icon = remember(tick, adapter.pkg) { AppUtils.get(adapter.pkg)?.icon?.toBitmap()?.asImageBitmap() }
            val actions = remember(tick) { homeActions(PrefManager.featureMultiBook, PrefManager.featureAssetManage, PrefManager.featureTag) }
            HomeSection(stringResource(R.string.home_section_shortcuts)) {
                HomeQuickGrid(actions) { a -> onAction(a) }
            }
            val switchTab = net.ankio.auto.ui.screen.home.LocalTabSwitcher.current
            HomeSection(
                stringResource(R.string.home_section_recent),
                action = stringResource(R.string.home_section_all),
                onAction = { switchTab(net.ankio.auto.ui.screen.home.HomeTabs.ORDER) },
            ) {
                net.ankio.auto.ui.screen.home.home.cards.recent.RecentBillsCard(recent) { bill ->
                    BaseSheetDialog.create<net.ankio.auto.ui.dialog.BillEditorDialog>(requireContext()).setBillInfo(bill)
                        .setOnConfirm { resumeTick++ }.show()
                }
            }
            HomeSection(stringResource(R.string.home_section_book_app)) {
                BookAppCard(
                    adapter.name, adapter.pkg, icon, adapter.supportSyncAssets(),
                    onAppClick = { BaseSheetDialog.create<AppDialog>(requireContext()).setOnClose { resumeTick++ }.show() },
                    onSync = { adapter.syncAssets() },
                )
            }
        }
    }

    private fun onAction(a: HomeAction) {
        val nav = appNav()
        when (a) {
            HomeAction.DATA -> nav.navigate(R.id.dataPage)
            HomeAction.RULES -> nav.navigate(R.id.rulePage)
            HomeAction.BOOKS -> nav.navigate(R.id.bookPage)
            HomeAction.CATEGORY -> BaseSheetDialog.create<BookSelectorDialog>(requireContext())
                .setShowSelect(false)
                .setTitle(getString(R.string.title_category))
                .setCallback { book, _ ->
                    nav.navigate(R.id.categoryPage, android.os.Bundle().apply {
                        putString(CategoryPage.ARG_BOOK_MODEL, Gson().toJson(book))
                    })
                }.show()
            HomeAction.CATEGORY_MAP -> nav.navigate(R.id.mappingPage, MappingPage.args(net.ankio.auto.ui.screen.mapping.MappingTab.Category))
            HomeAction.ASSETS -> nav.navigate(R.id.assetPage)
            HomeAction.ASSET_MAP -> nav.navigate(R.id.mappingPage, MappingPage.args(net.ankio.auto.ui.screen.mapping.MappingTab.Asset))
            HomeAction.TAG -> nav.navigate(R.id.tagPage)
            HomeAction.WHITELIST -> nav.navigate(R.id.appWhiteListPage)
            HomeAction.DATA_FILTER -> nav.navigate(R.id.dataFilterPage)
        }
    }
}
