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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.automirrored.filled.Label
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Money
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.ViewModel
import net.ankio.auto.R
import net.ankio.auto.adapter.AppAdapterManager
import net.ankio.auto.constant.BookFeatures
import net.ankio.auto.utils.PrefManager

/** 功能项数据：图标、标题、描述、PrefManager 读写 */
data class FeatureItem(
    val feature: BookFeatures,
    val iconVector: ImageVector,
    @param:StringRes val titleRes: Int,
    @param:StringRes val descRes: Int,
    val getter: () -> Boolean,
    val setter: (Boolean) -> Unit
)

/** 功能选择页 ViewModel：功能列表、支持状态均由 VM 提供 */
class FeatureViewModel : ViewModel() {

    val expandedIndexState = mutableIntStateOf(-1)

    /** 当前记账应用支持的功能 */
    val supportedFeatures: Set<BookFeatures> =
        AppAdapterManager.adapter().features().toSet()

    /** 功能列表，顺序与原版 XML 一致 */
    val featureItems: List<FeatureItem> = listOf(
        FeatureItem(
            BookFeatures.ASSET_MANAGE,
            Icons.Filled.AccountBalance,
            R.string.feature_asset_manage,
            R.string.feature_asset_manage_desc,
            { PrefManager.featureAssetManage },
            { PrefManager.featureAssetManage = it }),
        FeatureItem(
            BookFeatures.MULTI_BOOK,
            Icons.AutoMirrored.Filled.MenuBook,
            R.string.feature_multi_book,
            R.string.feature_multi_book_desc,
            { PrefManager.featureMultiBook },
            { PrefManager.featureMultiBook = it }),
        FeatureItem(
            BookFeatures.REIMBURSEMENT,
            Icons.Filled.Receipt,
            R.string.feature_reimbursement,
            R.string.feature_reimbursement_desc,
            { PrefManager.featureReimbursement },
            { PrefManager.featureReimbursement = it }),
        FeatureItem(
            BookFeatures.DEBT,
            Icons.Filled.Money,
            R.string.feature_leading,
            R.string.feature_leading_desc,
            { PrefManager.featureDebt },
            { PrefManager.featureDebt = it }),
        FeatureItem(
            BookFeatures.FEE,
            Icons.Filled.LocalOffer,
            R.string.feature_fee,
            R.string.feature_fee_desc,
            { PrefManager.featureFee },
            { PrefManager.featureFee = it }),
        FeatureItem(
            BookFeatures.MULTI_CURRENCY,
            Icons.Filled.AttachMoney,
            R.string.feature_multi_currency,
            R.string.feature_multi_currency_desc,
            { PrefManager.featureMultiCurrency },
            { PrefManager.featureMultiCurrency = it }),
        FeatureItem(
            BookFeatures.TAG,
            Icons.AutoMirrored.Filled.Label,
            R.string.feature_tag,
            R.string.feature_tag_desc,
            { PrefManager.featureTag },
            { PrefManager.featureTag = it })
    )

    fun toggleExpandedIndex(index: Int) {
        expandedIndexState.intValue = if (expandedIndexState.intValue == index) -1 else index
    }
}
