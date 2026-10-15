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

package net.ankio.auto.ui.screen.setting

import net.ankio.auto.R
import net.ankio.auto.testing.MainDispatcherRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class FakeActivation(override var hasToken: Boolean = true) : ActivationRepository {
    var info: Map<String, String> = mapOf("count" to "3", "time" to "2027-01-01")
    var activateResult: String? = null
    var cleared = 0
    val codes = mutableListOf<String>()
    override suspend fun activate(code: String): String? { codes += code; if (activateResult == null) hasToken = true; return activateResult }
    override suspend fun info() = info
    override fun clearCache() { cleared++ }
}

class SettingViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun infoStates() {
        val repo = FakeActivation(hasToken = false)
        val vm = SettingViewModel(repo)
        vm.loadInfo()
        assertEquals(ActivationState(false, R.string.pro_activate_click_to_enter), vm.activation)
        repo.hasToken = true
        vm.loadInfo()
        assertEquals(ActivationState(true, R.string.pro_activate_info_format, listOf("3", "2027-01-01")), vm.activation)
        repo.info = mapOf("error" to "expired")
        vm.loadInfo()
        assertEquals(ActivationState(false, R.string.pro_activate_info_failed, listOf("expired")), vm.activation)
    }

    @Test fun activateValidatesTrimsAndRefreshes() {
        val repo = FakeActivation(hasToken = false)
        val msgs = mutableListOf<SettingMessage>()
        val vm = SettingViewModel(repo, msgs::add)
        vm.openActivate()
        vm.activate("   ")
        assertEquals(SettingMessage.Error(R.string.pro_activate_code_format_error), msgs.last())
        assertTrue(repo.codes.isEmpty())
        vm.activate("  ABC ")
        assertEquals(listOf("ABC"), repo.codes)
        assertEquals(SettingMessage.Info(R.string.pro_activate_success), msgs.last())
        assertEquals(1, repo.cleared)
        assertFalse(vm.showActivate)
        assertTrue(vm.activation.activated)
    }

    @Test fun activateFailureKeepsSheet() {
        val repo = FakeActivation().apply { activateResult = "invalid" }
        val msgs = mutableListOf<SettingMessage>()
        val vm = SettingViewModel(repo, msgs::add)
        vm.openActivate(); vm.activate("x")
        assertEquals(SettingMessage.Error(R.string.pro_activate_failed, listOf("invalid")), msgs.last())
        assertTrue(vm.showActivate)
    }
}
