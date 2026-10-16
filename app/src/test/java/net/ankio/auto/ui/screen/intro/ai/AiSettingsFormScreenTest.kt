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

package net.ankio.auto.ui.screen.intro.ai

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.R
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** AI 配置表单（AiConfigPage 与引导页共用） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class AiSettingsFormScreenTest {

    @get:Rule
    val compose = createComposeRule()

    private val ctx get() = ApplicationProvider.getApplicationContext<Application>()

    private fun render(result: AiTestResult?, onText: () -> Unit = {}, onVision: () -> Unit = {}) =
        compose.setContent {
            TestTheme {
                AiSettingsFormContent(
                    provider = "DeepSeek", token = "", apiUri = "", model = "",
                    providerList = listOf("DeepSeek"), models = emptyList(),
                    tokenErrorResId = null, testResult = result,
                    onProviderChange = {}, onTokenChange = {}, onApiUriChange = {}, onModelChange = {},
                    onProviderDropdownOpen = {}, onFetchModels = {},
                    onTestTextAi = onText, onTestVisionAi = onVision, onOpenGetTokenUrl = {},
                )
            }
        }

    @Test
    fun testButtonsInvokeCallbacks() {
        var text = 0
        var vision = 0
        render(null, onText = { text++ }, onVision = { vision++ })
        compose.onNodeWithText(ctx.getString(R.string.ai_test_text)).performClick()
        compose.onNodeWithText(ctx.getString(R.string.ai_test_vision)).performClick()
        assertEquals(1, text)
        assertEquals(1, vision)
    }

    @Test
    fun noConfigResultIsShown() {
        render(AiTestResult.NoConfig)
        compose.onNodeWithText(ctx.getString(R.string.ai_test_no_config), substring = true).assertExists()
    }

    @Test
    fun groupedRowsAndInlineEdit() {
        var uri = ""
        compose.setContent {
            TestTheme {
                AiSettingsFormContent(
                    provider = "DeepSeek", token = "", apiUri = "", model = "",
                    providerList = listOf("DeepSeek"), models = emptyList(),
                    tokenErrorResId = null, testResult = null,
                    onProviderChange = {}, onTokenChange = {}, onApiUriChange = { uri = it }, onModelChange = {},
                    onProviderDropdownOpen = {}, onFetchModels = {},
                    onTestTextAi = {}, onTestVisionAi = {}, onOpenGetTokenUrl = {},
                )
            }
        }
        listOf(AiFormTags.PROVIDER, AiFormTags.URI, AiFormTags.TOKEN, AiFormTags.MODEL).forEach {
            compose.onNodeWithTag(it, useUnmergedTree = true).assertExists()
        }
        compose.onNodeWithText("DeepSeek", useUnmergedTree = true).assertExists()
        compose.onNode(androidx.compose.ui.test.hasSetTextAction() and androidx.compose.ui.test.hasAnyAncestor(androidx.compose.ui.test.hasTestTag(AiFormTags.URI)), useUnmergedTree = true)
            .performTextInput("https://x")
        assertEquals("https://x", uri)
    }
}
