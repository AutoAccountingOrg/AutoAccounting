/*
 * Copyright (C) 2023 ankio(ankio@ankio.net)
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
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import net.ankio.auto.ui.api.LocalAppNavigator
import androidx.compose.runtime.DisposableEffect
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import net.ankio.auto.R
import net.ankio.auto.ui.api.BaseComposeActivity
import net.ankio.auto.ui.api.BaseSheetDialog
import net.ankio.auto.ui.dialog.UpdateDialog
import net.ankio.auto.ui.nav.AppNavigator
import net.ankio.auto.ui.nav.AppNavigatorOwner
import net.ankio.auto.ui.nav.ComposeNavigator
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import net.ankio.auto.ui.screen.home.HomeScreen
import net.ankio.auto.ui.vm.HomeActivityVm
import net.ankio.auto.update.AppUpdateHelper
import net.ankio.auto.update.RuleUpdateHelper
import net.ankio.auto.utils.CustomTabsHelper

class HomeActivity : BaseComposeActivity(), AppNavigatorOwner {
    private var navController: NavHostController? = null
    override val navigator: AppNavigator = ComposeNavigator { navController }

    private val vm: HomeActivityVm by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupUpdateListeners()
    }

    /** 注册 VM 的 LiveData 观察，用于展示规则/应用更新弹窗 */
    private fun setupUpdateListeners() {
        vm.appUpdateModel.observe(this) { model ->
            if (model == null) return@observe
            vm.consumeAppUpdate()
            BaseSheetDialog.create<UpdateDialog>(this)
                .setUpdateModel(model)
                .setRuleTitle(getString(R.string.app))
                .setOnClickUpdate {
                    CustomTabsHelper.launchUrl(AppUpdateHelper.buildApkUrl(model.version).toUri())
                }
                .show()
        }

        vm.ruleUpdateModel.observe(this) { model ->
            if (model == null) return@observe
            vm.consumeRuleUpdate()
            BaseSheetDialog.create<UpdateDialog>(this)
                .setUpdateModel(model)
                .setRuleTitle(getString(R.string.rule))
                .setOnClickUpdate {
                    lifecycleScope.launch {
                        RuleUpdateHelper.updateRule(this@HomeActivity, model)
                        vm.refreshStatus(this@HomeActivity)
                    }
                }
                .show()
        }
    }

    @Composable
    override fun Content() {
        val lifecycleOwner = LocalLifecycleOwner.current

        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_RESUME -> vm.startSyncUpdateTask()
                    Lifecycle.Event.ON_STOP -> vm.startAutoBackup()
                    else -> {}
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val controller = rememberNavController()
        navController = controller
        CompositionLocalProvider(LocalAppNavigator provides navigator) { HomeScreen(controller) }
    }
}
