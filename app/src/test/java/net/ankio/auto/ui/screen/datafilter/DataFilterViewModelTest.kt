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

package net.ankio.auto.ui.screen.datafilter

import org.junit.Assert.assertEquals
import org.junit.Test

class DataFilterViewModelTest {

    private class FakeStore(override var whitelist: String = "", override var blacklist: String = "") : DataFilterStore

    @Test
    fun loadsInitialValuesFromStore() {
        val vm = DataFilterViewModel(FakeStore("微信\n支付宝", "红包"))
        assertEquals("微信\n支付宝", vm.whitelist)
        assertEquals("红包", vm.blacklist)
    }

    @Test
    fun saveNormalizesLines() {
        val store = FakeStore()
        val vm = DataFilterViewModel(store)
        vm.onWhitelistChange("  微信 \n\n支付宝\n微信\n")
        vm.onBlacklistChange("\n红包\n ")
        vm.save()
        assertEquals("微信\n支付宝", store.whitelist)
        assertEquals("红包", store.blacklist)
    }

    @Test
    fun editsAreNotPersistedUntilSave() {
        val store = FakeStore("a")
        DataFilterViewModel(store).onWhitelistChange("b")
        assertEquals("a", store.whitelist)
    }
}
