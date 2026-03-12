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

package net.ankio.auto.ui.screen.intro.feature

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Label
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Receipt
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewParameter
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import net.ankio.auto.R
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.constant.BookFeatures
import net.ankio.auto.ui.components.CardGroupSpacer
import net.ankio.auto.ui.components.ExpandableCard
import net.ankio.auto.ui.screen.intro.IntroPage
import net.ankio.auto.ui.components.cardPosition
import net.ankio.auto.utils.PrefManager
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeIcon
import net.ankio.theme.compat.ThemePrimaryButton
import net.ankio.theme.compat.ThemeSecondaryButton
import net.ankio.theme.compat.ThemeSwitch
import net.ankio.theme.compat.ThemeText
import net.ankio.theme.PreviewAll
import net.ankio.theme.PreviewAllThemes
import net.ankio.theme.ThemePreviewConfig
import net.ankio.theme.ThemePreviewParameterProvider

/** 功能项数据：图标、标题、描述、PrefManager 读写 */
private data class FeatureItem(
    val feature: BookFeatures,
    val iconVector: ImageVector,
    @StringRes val titleRes: Int,
    @StringRes val descRes: Int,
    val getter: () -> Boolean,
    val setter: (Boolean) -> Unit
)

/** 功能列表，顺序与原版 XML 一致 */
private fun featureItems(): List<FeatureItem> = listOf(
    FeatureItem(
        BookFeatures.ASSET_MANAGE,
        Icons.Filled.AccountBalance,
        R.string.feature_asset_manage,
        R.string.feature_asset_manage_desc,
        { PrefManager.featureAssetManage },
        { PrefManager.featureAssetManage = it }
    ),
    FeatureItem(
        BookFeatures.MULTI_BOOK,
        Icons.Filled.MenuBook,
        R.string.feature_multi_book,
        R.string.feature_multi_book_desc,
        { PrefManager.featureMultiBook },
        { PrefManager.featureMultiBook = it }
    ),
    FeatureItem(
        BookFeatures.REIMBURSEMENT,
        Icons.Filled.Receipt,
        R.string.feature_reimbursement,
        R.string.feature_reimbursement_desc,
        { PrefManager.featureReimbursement },
        { PrefManager.featureReimbursement = it }
    ),
    FeatureItem(
        BookFeatures.DEBT,
        Icons.Filled.Money,
        R.string.feature_leading,
        R.string.feature_leading_desc,
        { PrefManager.featureDebt },
        { PrefManager.featureDebt = it }
    ),
    FeatureItem(
        BookFeatures.FEE,
        Icons.Filled.LocalOffer,
        R.string.feature_fee,
        R.string.feature_fee_desc,
        { PrefManager.featureFee },
        { PrefManager.featureFee = it }
    ),
    FeatureItem(
        BookFeatures.MULTI_CURRENCY,
        Icons.Filled.AttachMoney,
        R.string.feature_multi_currency,
        R.string.feature_multi_currency_desc,
        { PrefManager.featureMultiCurrency },
        { PrefManager.featureMultiCurrency = it }
    ),
    FeatureItem(
        BookFeatures.TAG,
        Icons.Filled.Label,
        R.string.feature_tag,
        R.string.feature_tag_desc,
        { PrefManager.featureTag },
        { PrefManager.featureTag = it }
    )
)

/**
 * 引导页 – 功能选择（资产管理、多账本、报销等）。
 *
 * 根据当前记账应用适配器决定各功能是否可用，可用则显示 Switch 供用户勾选。
 */
@Composable
fun FeatureScreen(
    vm: net.ankio.auto.ui.screen.intro.IntroViewModel,
    onBack: () -> Unit,
    onNext: () -> Unit,
    featureVm: FeatureViewModel = viewModel()
) {
    val bookAdapter = remember { AppAdapterManager.adapter() }
    val supportedFeatures = remember(bookAdapter) { bookAdapter.features() }
    val expandedIndex by featureVm.expandedIndexState

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AnkioTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.systemBars)
            .padding(24.dp)
    ) {
        ThemeText(
            text = stringResource(R.string.title_feature_select),
            style = AnkioTheme.textStyles.title1,
            color = AnkioTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        ThemeText(
            text = stringResource(R.string.subtitle_feature_select),
            style = AnkioTheme.textStyles.body1,
            color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f)
        )
        Spacer(Modifier.height(24.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
        ) {
            featureItems().forEachIndexed { i, item ->
                val supported = item.feature in supportedFeatures
                var checked by remember(item.feature) { mutableStateOf(item.getter()) }
                if (!supported) {
                    LaunchedEffect(supported) { item.setter(false) }
                }
                ExpandableCard(
                    iconVector = item.iconVector,
                    title = stringResource(item.titleRes),
                    expanded = expandedIndex == i,
                    position = cardPosition(i, featureItems().size),
                    onClick = { featureVm.toggleExpandedIndex(i) },
                    headerTrailing = {
                        ThemeSwitch(
                            checked = if (supported) checked else false,
                            onCheckedChange = {
                                if (supported) {
                                    checked = it
                                    item.setter(it)
                                }
                            },
                            enabled = supported
                        )
                    }
                ) {
                    ThemeText(
                        text = stringResource(item.descRes),
                        style = AnkioTheme.textStyles.body1,
                        color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                        modifier = Modifier.padding(top = 12.dp)
                    )
                }
                if (i < featureItems().lastIndex) CardGroupSpacer()
            }
        }

        Spacer(Modifier.height(24.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            ThemeSecondaryButton(onClick = onBack, modifier = Modifier.weight(1f)) {
                ThemeIcon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = AnkioTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(8.dp))
                ThemeText(
                    text = stringResource(R.string.action_back),
                    style = AnkioTheme.textStyles.button,
                    color = AnkioTheme.colorScheme.onSurface
                )
            }
            Spacer(Modifier.width(8.dp))
            ThemePrimaryButton(
                onClick = { vm.navigateTo(IntroPage.SYNC) },
                modifier = Modifier.weight(1f)
            ) {
                ThemeText(
                    text = stringResource(R.string.action_next),
                    style = AnkioTheme.textStyles.button,
                    color = AnkioTheme.colorScheme.onPrimary
                )
                Spacer(Modifier.width(8.dp))
                ThemeIcon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                    tint = AnkioTheme.colorScheme.onPrimary
                )
            }
        }
    }
}

/** 功能选择页预览 */
@PreviewAll
@Composable
private fun FeatureScreenPreview(
    @PreviewParameter(ThemePreviewParameterProvider::class) config: ThemePreviewConfig
) {
    PreviewAllThemes(config) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(AnkioTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.systemBars)
                .padding(24.dp)
        ) {
            ThemeText(
                text = stringResource(R.string.title_feature_select),
                style = AnkioTheme.textStyles.title1,
                color = AnkioTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))
            ThemeText(
                text = stringResource(R.string.subtitle_feature_select),
                style = AnkioTheme.textStyles.body1,
                color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f)
            )
            Spacer(Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                featureItems().forEachIndexed { i, item ->
                    var checked by remember(item.feature) { mutableStateOf(item.getter()) }
                    ExpandableCard(
                        iconVector = item.iconVector,
                        title = stringResource(item.titleRes),
                        expanded = i == 0,
                        position = cardPosition(i, featureItems().size),
                        onClick = {},
                        headerTrailing = {
                            ThemeSwitch(
                                checked = checked,
                                onCheckedChange = { checked = it; item.setter(it) },
                                enabled = true
                            )
                        }
                    ) {
                        ThemeText(
                            text = stringResource(item.descRes),
                            style = AnkioTheme.textStyles.body1,
                            color = AnkioTheme.colorScheme.onSurface.copy(alpha = 0.72f),
                            modifier = Modifier.padding(top = 12.dp)
                        )
                    }
                    if (i < featureItems().lastIndex) CardGroupSpacer()
                }
            }
            Spacer(Modifier.height(24.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                ThemeSecondaryButton(onClick = {}, modifier = Modifier.weight(1f)) {
                    ThemeIcon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = AnkioTheme.colorScheme.onSurface
                    )
                    Spacer(Modifier.width(8.dp))
                    ThemeText(
                        text = stringResource(R.string.action_back),
                        style = AnkioTheme.textStyles.button,
                        color = AnkioTheme.colorScheme.onSurface
                    )
                }
                Spacer(Modifier.width(8.dp))
                ThemePrimaryButton(onClick = {}, modifier = Modifier.weight(1f)) {
                    ThemeText(
                        text = stringResource(R.string.action_next),
                        style = AnkioTheme.textStyles.button,
                        color = AnkioTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                    ThemeIcon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = AnkioTheme.colorScheme.onPrimary
                    )
                }
            }
        }
    }
}
