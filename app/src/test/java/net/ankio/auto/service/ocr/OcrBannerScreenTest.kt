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
package net.ankio.auto.service.ocr

import android.app.Application
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import net.ankio.auto.testing.TestTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OcrBannerScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun phasesSwitchIndicator() {
        val state = OcrBannerState("OCR…")
        compose.setContent { TestTheme { OcrBanner(state) } }
        compose.onNodeWithTag(OcrBannerTags.PROGRESS, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(OcrBannerTags.TEXT, useUnmergedTree = true).assertTextEquals("OCR…")
        compose.runOnIdle { state.phase = OcrPhase.SUCCESS; state.text = "¥100.00" }
        compose.onNodeWithTag(OcrBannerTags.PROGRESS, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(OcrBannerTags.SUCCESS, useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(OcrBannerTags.TEXT, useUnmergedTree = true).assertTextEquals("¥100.00")
        compose.runOnIdle { state.phase = OcrPhase.ERROR }
        compose.onNodeWithTag(OcrBannerTags.ERROR, useUnmergedTree = true).assertExists()
    }
}
