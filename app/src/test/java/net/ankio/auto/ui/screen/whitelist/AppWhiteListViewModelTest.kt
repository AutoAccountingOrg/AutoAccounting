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

package net.ankio.auto.ui.screen.whitelist

import net.ankio.auto.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class FakeWhiteListRepository(override var whiteList: List<String> = emptyList()) : WhiteListRepository {
    override suspend fun installed() = listOf(
        WhiteListApp("com.android.settings", "Settings", system = true),
        WhiteListApp("com.zzz.game", "Game", system = false),
        WhiteListApp("com.eg.android.AlipayGphone", "支付宝", system = false),
        WhiteListApp("com.tencent.mm", "WeChat", system = false),
    )
}

class AppWhiteListViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun sortSelectedFinanceUserSystem() {
        val vm = AppWhiteListViewModel(FakeWhiteListRepository(listOf("com.tencent.mm")))
        assertEquals(listOf("com.tencent.mm", "com.eg.android.AlipayGphone", "com.zzz.game", "com.android.settings"),
            vm.apps.map { it.packageName })
    }

    @Test fun searchByNameOrPackage() {
        val vm = AppWhiteListViewModel(FakeWhiteListRepository())
        vm.onQuery("set")
        assertEquals(listOf("com.android.settings"), vm.apps.map { it.packageName })
        vm.onQuery("TENCENT")
        assertEquals(listOf("com.tencent.mm"), vm.apps.map { it.packageName })
    }

    @Test fun togglePersistsKeepingOrder() {
        val repo = FakeWhiteListRepository(listOf("a", "b"))
        val vm = AppWhiteListViewModel(repo)
        vm.toggle(vm.apps.first { it.packageName == "com.zzz.game" })
        assertEquals(listOf("a", "b", "com.zzz.game"), repo.whiteList)
        vm.toggle(WhiteListApp("a", "", false))
        assertEquals(listOf("b", "com.zzz.game"), repo.whiteList)
    }
}
