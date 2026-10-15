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

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import net.ankio.auto.service.ocr.PageSignature
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PageSignaturesScreenTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun emptyStateShown() {
        compose.setContent { TestTheme { PageSignaturesScreen(PageSignaturesViewModel(FakePageSignatureRepository()), onBack = {}) } }
        compose.onNodeWithTag(PageSignaturesTags.EMPTY).assertExists()
    }

    @Test
    fun longPressThenConfirmDeletes() {
        val sig = PageSignature("com.tencent.mm", "PayActivity")
        val repo = FakePageSignatureRepository(sig)
        val vm = PageSignaturesViewModel(repo)
        compose.setContent { TestTheme { PageSignaturesScreen(vm, onBack = {}) } }

        compose.onNodeWithTag(PageSignaturesTags.row(sig.key())).performTouchInput { longClick() }
        compose.waitForIdle()
        assertTrue("长按应弹出删除确认", vm.pendingDelete != null)
        // 确认面板是独立窗口（ModalBottomSheet），需在全部根节点中查找
        compose.onNodeWithTag(PageSignaturesTags.CONFIRM, useUnmergedTree = true).performClick()
        compose.waitForIdle()

        assertTrue(repo.items.isEmpty())
        compose.onNodeWithTag(PageSignaturesTags.EMPTY).assertExists()
    }
}
