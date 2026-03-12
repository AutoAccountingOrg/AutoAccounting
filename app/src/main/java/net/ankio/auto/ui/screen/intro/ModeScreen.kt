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

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Extension
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.components.cardPosition
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider
import net.ankio.auto.utils.PrefManager

/**
 * 模式选择项数据。
 *
 * @param mode      对应的 WorkMode
 * @param iconRes   图标 drawable 资源
 * @param titleRes  标题字符串资源
 * @param descRes   描述字符串资源
 */
private data class ModeItem(
    val mode: WorkMode,
    val iconVector: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int
)

/** 三种工作模式，顺序与原版 XML 一致 */
private val modeItems = listOf(
    ModeItem(
        WorkMode.Xposed,
        Icons.Filled.Extension,
        R.string.xposed_mode_title,
        R.string.xposed_mode_description
    ),
    ModeItem(
        WorkMode.LSPatch,
        Icons.Filled.Extension,
        R.string.lspatch_mode_title,
        R.string.lspatch_mode_description
    ),
    ModeItem(
        WorkMode.Ocr,
        Icons.Filled.DocumentScanner,
        R.string.ocr_mode_title,
        R.string.ocr_mode_description
    )
)

/**
 * 引导页 – 工作模式选择。
 *
 * 手风琴卡片组，展开即选中。点击"下一步"将选中模式持久化到 PrefManager。
 *
 * @param vm     引导页 ViewModel
 * @param onBack 返回上一页回调
 * @param onNext 进入下一页回调
 */
/** 入口：从 ViewModel/PrefManager 读取初始状态，委托给无状态内容层 */
@Composable
fun ModeScreen(
    vm: IntroViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val saved = WorkMode.entries.indexOf(PrefManager.workMode)
    ModeScreenContent(
        initialIndex = if (saved >= 0) saved else 0,
        onBack = onBack,
        onNext = { index ->
            PrefManager.workMode = modeItems[index].mode
            onNext()
        }
    )
}

@PreviewAll
@Composable
private fun ModeScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) { ModeScreenContent(initialIndex = 0, onBack = {}, onNext = { _ -> }) }
}


/**
 * ModeScreen 无状态内容层，不依赖 ViewModel 和 PrefManager，可直接预览。
 *
 * @param initialIndex 初始选中索引
 * @param onBack       返回回调
 * @param onNext       下一步回调，参数为当前选中索引
 */
@Composable
private fun ModeScreenContent(
    initialIndex: Int = 0,
    onBack: () -> Unit,
    onNext: (selectedIndex: Int) -> Unit
) {
    var selectedIndex by remember { mutableIntStateOf(initialIndex) }

    val colors = AnkioTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp)
    ) {
        ThemeText(
            text = stringResource(R.string.select_work_mode),
            style = AnkioTheme.textStyles.title1,
            color = colors.onBackground
        )
        Spacer(Modifier.height(8.dp))
        ThemeText(
            text = stringResource(R.string.select_work_mode_subtitle),
            style = AnkioTheme.textStyles.body1,
            color = colors.onSurface.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            modeItems.forEachIndexed { i, item ->
                ExpandableCard(
                    iconVector = item.iconVector,
                    title = stringResource(item.titleRes),
                    expanded = selectedIndex == i,
                    position = cardPosition(i, modeItems.size),
                    onClick = { selectedIndex = i }
                ) {
                    ThemeText(
                        text = stringResource(item.descRes),
                        style = AnkioTheme.textStyles.body1,
                        color = colors.onSurface.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                if (i < modeItems.lastIndex) CardGroupSpacer()
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            ThemeSecondaryButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                ThemeIcon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.onSurface
                )
                Spacer(Modifier.width(8.dp))
                ThemeText(
                    stringResource(R.string.action_back),
                    AnkioTheme.textStyles.body1,
                    colors.onSurface
                )
            }
            Spacer(Modifier.width(8.dp))
            ThemePrimaryButton(
                onClick = { onNext(selectedIndex) },
                modifier = Modifier.weight(1f)
            ) {
                ThemeText(
                    stringResource(R.string.action_next),
                    AnkioTheme.textStyles.body1,
                    colors.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                ThemeIcon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = colors.onPrimary
                )
            }
        }
    }
}
