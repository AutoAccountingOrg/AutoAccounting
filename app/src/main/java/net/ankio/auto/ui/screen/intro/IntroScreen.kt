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

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.storage.Logger
import net.ankio.auto.ui.screen.intro.ai.AiScreen
import net.ankio.auto.ui.screen.intro.app.AppScreen
import net.ankio.auto.ui.screen.intro.feature.FeatureScreen
import net.ankio.auto.ui.screen.intro.home.HomeScreen
import net.ankio.auto.ui.screen.intro.keep.KeepScreen
import net.ankio.auto.ui.screen.intro.mode.ModeScreen
import net.ankio.auto.ui.screen.intro.permission.PermissionScreen
import net.ankio.auto.ui.screen.intro.success.SuccessScreen
import net.ankio.auto.ui.screen.intro.sync.SyncScreen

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
        LaunchedEffect(Unit) {
            onIntroCompleted()
        }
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
      androidx.compose.foundation.layout.Column(androidx.compose.ui.Modifier.fillMaxSize()) {
        IntroStepCounter(page)
        androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.weight(1f)) {
        when (page) {
            IntroPage.HOME -> HomeScreen(
                onStart = { vm.navigateTo(IntroPage.MODE) }
            )

            IntroPage.MODE -> ModeScreen(
                onBack = { vm.navigateTo(IntroPage.HOME) },
                onNext = { vm.navigateTo(IntroPage.PERMISSION) }
            )

            IntroPage.PERMISSION -> PermissionScreen(
                onBack = { vm.navigateTo(IntroPage.MODE) },
                onNext = { vm.navigateTo(IntroPage.KEEP) }
            )

            IntroPage.KEEP -> KeepScreen(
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
                onBack = { vm.navigateTo(IntroPage.FEATURE) },
                onNext = { vm.navigateTo(IntroPage.AI) }
            )

            IntroPage.AI -> AiScreen(
                vm = vm,
                onBack = { vm.navigateTo(IntroPage.SYNC) },
                onNext = { vm.navigateTo(IntroPage.SUCCESS) }
            )
            IntroPage.SUCCESS -> SuccessScreen(
                onCompleted = { vm.completeIntro() },
                summary = introSummaryText(),
            )
        }
        }
      }
    }
}


@androidx.compose.runtime.Composable
private fun introSummaryText(): String {
    val mode = androidx.compose.ui.res.stringResource(when (net.ankio.auto.utils.PrefManager.workMode) {
        net.ankio.auto.constant.WorkMode.Xposed -> net.ankio.auto.R.string.xposed_mode_title
        net.ankio.auto.constant.WorkMode.LSPatch -> net.ankio.auto.R.string.lspatch_mode_title
        else -> net.ankio.auto.R.string.ocr_mode_title
    })
    val app = net.ankio.auto.adapter.AppAdapterManager.adapterList()
        .firstOrNull { it.pkg == net.ankio.auto.utils.PrefManager.bookApp }?.name
    val ai = androidx.compose.ui.res.stringResource(
        if (net.ankio.auto.utils.PrefManager.featureAiAvailable) net.ankio.auto.R.string.intro_ai_on else net.ankio.auto.R.string.intro_ai_off)
    return IntroProgress.summary(mode, app, ai)
}
