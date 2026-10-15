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

package net.ankio.auto.ui.screen.remark

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemarkFormatViewModelTest {

    @Test
    fun insertAppendsPlaceholder() {
        val vm = RemarkFormatViewModel(load = { "买了" }, persist = {})
        vm.insert("【商品名称】")
        assertEquals("买了【商品名称】", vm.template)
    }

    @Test
    fun saveTrimsAndPersists() {
        var saved = ""
        val vm = RemarkFormatViewModel(load = { "" }, persist = { saved = it })
        vm.onTemplateChange("  【商户名称】 - 【金额】 \n")
        vm.save()
        assertEquals("【商户名称】 - 【金额】", saved)
    }

    @Test
    fun placeholdersMatchServerTemplate() {
        // 与 server BillMerger.getRemark 支持的占位符保持一致
        assertEquals(16, RemarkFormatViewModel.PLACEHOLDERS.size)
        assertTrue(RemarkFormatViewModel.PLACEHOLDERS.all { it.startsWith("【") && it.endsWith("】") })
    }
}
