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

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import net.ankio.auto.R
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeNavigationBar
import net.ankio.theme.compat.ThemeNavigationBarItem
import net.ankio.theme.compat.ThemeText

/**
 * 底部导航 Tab 枚举
 */
enum class HomeTabs(
    val titleResId: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME(R.string.title_home, Icons.Filled.Home, Icons.Outlined.Home),
    DATA(R.string.title_data, Icons.Filled.Description, Icons.Outlined.Description),
    RULE(R.string.title_rule, Icons.AutoMirrored.Filled.Rule, Icons.AutoMirrored.Outlined.Rule),
    ORDER(R.string.title_order, Icons.Filled.Receipt, Icons.Outlined.Receipt),
    SETTING(R.string.title_setting, Icons.Filled.Settings, Icons.Outlined.Settings),
}

/**
 * HomeActivity 的顶层 Compose Screen。
 *
 * 纯 Compose 底部导航 + AnimatedContent 切换子页面，
 * 替代原来的 NavHostFragment + BottomNavigationView。
 */
@Composable
fun HomeScreen() {
    var currentTab by rememberSaveable { mutableStateOf(HomeTabs.HOME) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top))
    ) {
        // 内容区域
        AnimatedContent(
            targetState = currentTab,
            modifier = Modifier.weight(1f),
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "HomeTabTransition"
        ) { tab ->
            when (tab) {
                HomeTabs.HOME -> PlaceholderPage("Home")
                HomeTabs.DATA -> PlaceholderPage("Data")
                HomeTabs.RULE -> PlaceholderPage("Rule")
                HomeTabs.ORDER -> PlaceholderPage("Order")
                HomeTabs.SETTING -> PlaceholderPage("Setting")
            }
        }

        // 底部导航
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

/** 占位页面，后续逐个替换为真实内容 */
@Composable
private fun PlaceholderPage(name: String) {
    val colors = AnkioTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background),
        contentAlignment = Alignment.Center
    ) {
        ThemeText(
            text = name,
            style = AnkioTheme.textStyles.title1,
            color = colors.onBackground
        )
    }
}




