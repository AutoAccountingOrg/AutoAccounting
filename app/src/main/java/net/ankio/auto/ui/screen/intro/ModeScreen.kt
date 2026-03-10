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

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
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
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import net.ankio.auto.R
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.components.cardPosition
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
    @DrawableRes val iconRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int
)

/** 三种工作模式，顺序与原版 XML 一致 */
private val modeItems = listOf(
    ModeItem(
        WorkMode.Xposed,
        R.drawable.xposed_framework_icon,
        R.string.xposed_mode_title,
        R.string.xposed_mode_description
    ),
    ModeItem(
        WorkMode.LSPatch,
        R.drawable.xposed_framework_icon,
        R.string.lspatch_mode_title,
        R.string.lspatch_mode_description
    ),
    ModeItem(
        WorkMode.Ocr,
        R.drawable.scanner_svgrepo_com,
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
@Composable
fun ModeScreen(
    vm: IntroViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    /* 当前选中索引，恢复已持久化的选择 */
    var selectedIndex by remember {
        val saved = WorkMode.entries.indexOf(PrefManager.workMode)
        mutableIntStateOf(if (saved >= 0) saved else 0)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp)
    ) {
        /* 标题 */
        Text(
            text = stringResource(R.string.select_work_mode),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.select_work_mode_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(24.dp))

        /* 模式卡片组（手风琴） */
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            modeItems.forEachIndexed { i, item ->
                ExpandableCard(
                    iconRes = item.iconRes,
                    title = stringResource(item.titleRes),
                    expanded = selectedIndex == i,
                    position = cardPosition(i, modeItems.size),
                    onClick = { selectedIndex = i }
                ) {
                    Text(
                        text = stringResource(item.descRes),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                if (i < modeItems.lastIndex) CardGroupSpacer()
            }
        }

        Spacer(Modifier.height(24.dp))

        /* 底部按钮 */
        Row(modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painterResource(R.drawable.ic_arrow_back),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.action_back))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    PrefManager.workMode = modeItems[selectedIndex].mode
                    onNext()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.action_next))
                Spacer(Modifier.width(8.dp))
                Icon(
                    painterResource(R.drawable.ic_arrow_forward_24),
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
