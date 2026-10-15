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

package net.ankio.auto.ui.screen.pagesig

import net.ankio.auto.service.ocr.PageSignature
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageSignaturesViewModelTest {

    private val wechat = PageSignature("com.tencent.mm", "PayActivity", "abc")
    private val unknown = PageSignature("com.example", "")

    @Test
    fun rowsResolveAppNameAndFallbacks() {
        val vm = PageSignaturesViewModel(FakePageSignatureRepository(wechat, unknown))
        assertEquals(listOf("微信", "com.example"), vm.rows.map { it.appName })
        assertEquals("-", vm.rows[1].activity)
        assertNull(vm.rows[1].fingerprint)
        assertEquals("abc", vm.rows[0].fingerprint)
    }

    @Test
    fun cancelKeepsItem() {
        val repo = FakePageSignatureRepository(wechat)
        val vm = PageSignaturesViewModel(repo)
        vm.requestDelete(vm.rows[0])
        vm.cancelDelete()
        assertNull(vm.pendingDelete)
        assertEquals(1, repo.items.size)
    }

    @Test
    fun confirmRemovesAndRefreshes() {
        val repo = FakePageSignatureRepository(wechat, unknown)
        val vm = PageSignaturesViewModel(repo)
        vm.requestDelete(vm.rows[0])
        vm.confirmDelete()
        assertEquals(listOf(unknown), repo.items)
        assertEquals(1, vm.rows.size)
        assertNull(vm.pendingDelete)
    }

    @Test
    fun confirmWithoutPendingIsNoop() {
        val repo = FakePageSignatureRepository(wechat)
        PageSignaturesViewModel(repo).confirmDelete()
        assertEquals(1, repo.items.size)
    }
}
