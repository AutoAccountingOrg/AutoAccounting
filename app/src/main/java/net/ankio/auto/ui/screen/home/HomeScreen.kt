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
package net.ankio.auto.ui.screen.home

import android.os.Bundle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Rule
import androidx.compose.material.icons.automirrored.outlined.Rule
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Receipt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Box
import net.ankio.auto.ui.api.LocalAppNavigator
import net.ankio.auto.ui.nav.NavDest
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.fragment.compose.AndroidFragment
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import net.ankio.auto.R
import net.ankio.auto.ui.nav.NavRegistry
import net.ankio.theme.compat.ThemeNavigationBar
import net.ankio.theme.compat.ThemeNavigationBarItem

/** 底部导航 Tab；dest 为对应页面的目的地 id */
enum class HomeTabs(
    val titleResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val dest: Int,
) {
    HOME(R.string.title_home, Icons.Filled.Home, Icons.Outlined.Home, R.id.homeFragment),
    DATA(R.string.title_data, Icons.Filled.Description, Icons.Outlined.Description, R.id.dataFragment),
    RULE(R.string.title_rule, Icons.AutoMirrored.Filled.Rule, Icons.AutoMirrored.Outlined.Rule, R.id.ruleFragment),
    ORDER(R.string.title_order, Icons.Filled.Receipt, Icons.Outlined.Receipt, R.id.orderFragment),
    SETTING(R.string.title_setting, Icons.Filled.Settings, Icons.Outlined.Settings, R.id.settingFragment),
}

/** HomeActivity 顶层：NavHost（Tab 页 + 所有子页面） */
@Composable
fun HomeScreen(navController: NavHostController) {
    NavHost(
        navController = navController,
        startDestination = NavRegistry.TABS,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
    ) {
        composable(NavRegistry.TABS) { TabsPage() }
        composable(
            NavRegistry.PAGE,
            arguments = listOf(
                navArgument("dest") { type = NavType.IntType },
                navArgument("n") { type = NavType.IntType },
            ),
        ) { entry ->
            val dest = entry.arguments?.getInt("dest") ?: return@composable
            val args = remember(entry) {
                entry.savedStateHandle.get<Bundle>(NavRegistry.ARGS_KEY) ?: Bundle()
            }
            NavDestination(
                NavRegistry.destOf(dest),
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Bottom)),
                args,
            )
        }
    }
}

@Composable
private fun TabsPage() {
    var currentTab by rememberSaveable { mutableStateOf(HomeTabs.HOME) }
    Column(Modifier.fillMaxSize()) {
        key(currentTab) {
            NavDestination(NavRegistry.destOf(currentTab.dest), Modifier.weight(1f), Bundle())
        }
        ThemeNavigationBar {
            HomeTabs.entries.forEach { tab ->
                val selected = currentTab == tab
                ThemeNavigationBarItem(
                    selected = selected,
                    onClick = { currentTab = tab },
                    icon = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    label = stringResource(tab.titleResId),
                )
            }
        }
    }
}

/** 渲染一个目的地：Compose 页面直接组合；未迁移的 Fragment 仍经 AndroidFragment 承载 */
@Composable
private fun NavDestination(dest: NavDest, modifier: Modifier, args: Bundle) {
    when (dest) {
        is NavDest.Page -> {
            val navigator = LocalAppNavigator.current
            val page = remember(dest) { dest.create().also { it.arguments = args } }
            Box(modifier) { page.Render(navigator) }
        }
        is NavDest.FragmentDest -> AndroidFragment(clazz = dest.clazz, modifier = modifier, arguments = args)
    }
}
