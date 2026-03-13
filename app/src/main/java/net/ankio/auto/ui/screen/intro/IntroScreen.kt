/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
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

package net.ankio.auto.ui.screen.intro

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.screen.intro.ai.AiScreen
import net.ankio.auto.ui.screen.intro.app.AppScreen
import net.ankio.auto.ui.screen.intro.feature.FeatureScreen
import net.ankio.auto.ui.screen.intro.home.HomeScreen
import net.ankio.auto.ui.screen.intro.keep.KeepScreen
import net.ankio.auto.ui.screen.intro.mode.ModeScreen
import net.ankio.auto.ui.screen.intro.permission.PermissionScreen
import net.ankio.auto.ui.screen.intro.sync.SyncScreen
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider

/**
 * 引导流程的顶层 Screen。
 *
 * 根据 ViewModel 的 currentPage 切换子页面，
 * 用 AnimatedContent 提供左右滑动动画，替代原来的 ViewPager。
 *
 * @param onIntroCompleted 引导完成后的回调（由 Activity 决定跳转逻辑）
 */
@Composable
fun IntroScreen(
    onIntroCompleted: () -> Unit,
    vm: IntroViewModel = viewModel()
) {
    if (vm.introCompleted) {
        onIntroCompleted()
        return
    }

    AnimatedContent(
        targetState = vm.currentPage,
        transitionSpec = {
            val forward = targetState.ordinal > initialState.ordinal
            if (forward) {
                slideInHorizontally { it } togetherWith slideOutHorizontally { -it }
            } else {
                slideInHorizontally { -it } togetherWith slideOutHorizontally { it }
            }
        },
        label = "IntroPageTransition"
    ) { page ->
        when (page) {
            IntroPage.HOME -> HomeScreen(
                onStart = { vm.navigateTo(IntroPage.MODE) }
            )

            IntroPage.MODE -> ModeScreen(
                onBack = { vm.navigateTo(IntroPage.HOME) },
                onNext = { vm.navigateTo(IntroPage.PERMISSION) }
            )

            IntroPage.PERMISSION -> PermissionScreen(
                vm = vm,
                onBack = { vm.navigateTo(IntroPage.MODE) },
                onNext = { vm.navigateTo(IntroPage.KEEP) }
            )

            IntroPage.KEEP -> KeepScreen(
                vm = vm,
                onBack = { vm.navigateTo(IntroPage.PERMISSION) },
                onNext = { vm.navigateTo(IntroPage.APP) }
            )

            IntroPage.APP -> AppScreen(
                vm = vm,
                onBack = { vm.navigateTo(IntroPage.KEEP) },
                onNext = { vm.navigateTo(IntroPage.FEATURE) }
            )

            IntroPage.FEATURE -> FeatureScreen(
                vm = vm,
                onBack = { vm.navigateTo(IntroPage.APP) },
                onNext = { vm.navigateTo(IntroPage.SYNC) }
            )

            IntroPage.SYNC -> SyncScreen(
                vm = vm,
                onBack = { vm.navigateTo(IntroPage.FEATURE) },
                onNext = { vm.navigateTo(IntroPage.AI) }
            )

            IntroPage.AI -> AiScreen(
                vm = vm,
                onBack = { vm.navigateTo(IntroPage.AI) },
                onNext = { vm.navigateTo(IntroPage.SUCCESS) }
            )
            IntroPage.SUCCESS -> PlaceholderPage("Success")
        }
    }
}

/** 占位页面，后续逐个替换为真实内容 */
@Composable
private fun PlaceholderPage(name: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars),
        contentAlignment = Alignment.Center
    ) {
        Text(text = name, color = MaterialTheme.colorScheme.onBackground)
    }
}

@PreviewAll
@Composable
private fun PlaceholderPagePreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) { PlaceholderPage("Keep Alive") }
}
