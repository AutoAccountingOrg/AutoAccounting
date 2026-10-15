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

package net.ankio.auto.ui.screen.assetedit

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import org.ezbook.server.constant.AssetsType
import org.ezbook.server.constant.Currency
import org.ezbook.server.db.model.AssetsModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

fun aicon(name: String) = AssetsModel().apply { this.name = name; icon = "u/$name" }

class FakeAssetEditRepository(var existing: AssetsModel? = null) : AssetEditRepository {
    var iconList = listOf(aicon("支付宝"), aicon("微信"), aicon("招商银行"))
    val saved = mutableListOf<AssetsModel>()
    var saveId = 5L
    override suspend fun icons() = iconList
    override suspend fun get(id: Long) = existing
    override suspend fun save(model: AssetsModel): Long { saved += model; return saveId }
}

class AssetEditViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun typesAndFilter() {
        assertEquals(listOf(AssetsType.NORMAL, AssetsType.CREDIT), assetTypes(false))
        assertEquals(4, assetTypes(true).size)
        assertEquals(listOf("招商银行"), filterAssetIcons(listOf(aicon("微信"), aicon("招商银行")), "银行").map { it.name })
    }

    @Test fun createFlow() {
        val repo = FakeAssetEditRepository()
        val events = mutableListOf<AssetEditEvent>()
        val vm = AssetEditViewModel(0, repo, assetTypes(true), events::add)
        assertEquals("支付宝", vm.name)
        vm.selectIcon(repo.iconList[1]); assertEquals("微信", vm.name)
        vm.updateName("零钱"); vm.selectIcon(repo.iconList[2]); assertEquals("零钱", vm.name)
        vm.updateType(AssetsType.CREDIT); vm.updateCurrency(Currency.USD)
        vm.save()
        val m = repo.saved.single()
        assertEquals(listOf("零钱", "u/招商银行"), listOf(m.name, m.icon))
        assertEquals(AssetsType.CREDIT, m.type); assertEquals(Currency.USD, m.currency)
        assertEquals(listOf(AssetEditEvent.Toast(R.string.save_asset_success, false), AssetEditEvent.Close), events)
    }

    @Test fun editAndMissing() {
        val repo = FakeAssetEditRepository(AssetsModel().apply { id = 2; name = "我的卡"; icon = "u/微信"; type = AssetsType.CREDIT; currency = Currency.HKD })
        val vm = AssetEditViewModel(2, repo, assetTypes(false))
        vm.selectIcon(repo.iconList[0])
        assertEquals("我的卡", vm.name); assertEquals(AssetsType.CREDIT, vm.type); assertEquals(Currency.HKD, vm.currency)
        val events = mutableListOf<AssetEditEvent>()
        AssetEditViewModel(9, FakeAssetEditRepository(null), assetTypes(false), events::add)
        assertEquals(listOf(AssetEditEvent.Toast(R.string.asset_not_found, true), AssetEditEvent.Close), events)
    }

    @Test fun validation() {
        val repo = FakeAssetEditRepository().apply { iconList = emptyList(); saveId = 0 }
        val events = mutableListOf<AssetEditEvent>()
        val vm = AssetEditViewModel(0, repo, assetTypes(false), events::add)
        vm.save(); vm.updateName("x"); vm.save(); vm.selectIcon(aicon("y")); vm.save()
        assertEquals(listOf(R.string.asset_name_empty, R.string.asset_icon_empty, R.string.save_failed),
            events.map { (it as AssetEditEvent.Toast).res })
    }
}
