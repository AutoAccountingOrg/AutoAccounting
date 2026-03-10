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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import net.ankio.auto.storage.Logger
import net.ankio.auto.utils.PrefManager

/**
 * 引导页枚举。
 *
 * 顺序与原 IntroPagerAdapter.IntroPage 完全一致，
 * ordinal 直接作为持久化索引，保证升级时用户进度不丢失。
 */
enum class IntroPage {
    HOME,
    MODE,
    PERMISSION,
    KEEP,
    APP,
    FEATURE,
    SYNC,
    AI,
    SUCCESS;

    companion object {
        /** 根据持久化索引安全恢复页面，越界直接回到第一页 */
        fun fromIndex(index: Int): IntroPage =
            entries.getOrElse(index) { HOME }
    }
}

/**
 * 引导页 ViewModel。
 *
 * 整个引导流程的状态只有一个：当前页。
 * 页面跳转逻辑由各 Screen 调用 [navigateTo]，这里不做路由决策。
 */
class IntroViewModel : ViewModel() {
    /** 当前引导页 */
    var currentPage by mutableStateOf(IntroPage.fromIndex(PrefManager.introIndex))
        private set

    /** 是否已完成全部引导（最后一页之后） */
    var introCompleted by mutableStateOf(
        PrefManager.introIndex + 1 >= IntroPage.entries.size
    )
        private set

    init {
        Logger.i("Intro started at page: $currentPage")
    }

    /** 跳转到指定页面并持久化进度 */
    fun navigateTo(page: IntroPage) {
        Logger.i("Intro navigate: $currentPage -> $page")
        PrefManager.introIndex = page.ordinal
        currentPage = page
    }

    /** 标记引导完成 */
    fun completeIntro() {
        Logger.i("Intro completed")
        PrefManager.introIndex = IntroPage.entries.size
        introCompleted = true
    }
}
