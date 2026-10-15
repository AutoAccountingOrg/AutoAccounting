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
package net.ankio.auto.ui.screen.loading

import net.ankio.theme.loading.ThemeLoadingContent
import net.ankio.theme.loading.ThemeLoadingTags
import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
class LoadingScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun textHiddenWhenEmptyAndUpdatesLive() {
        var text by mutableStateOf<String?>(null)
        compose.setContent { TestTheme { ThemeLoadingContent(text) } }
        compose.onNodeWithTag(ThemeLoadingTags.ROOT).assertExists()
        compose.onNodeWithTag(ThemeLoadingTags.TEXT).assertDoesNotExist()
        text = "Backing up"
        compose.onNodeWithTag(ThemeLoadingTags.TEXT).assertTextEquals("Backing up")
    }

    private fun idle() = org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()

    @Test fun loadingUtilsShowsUpdatesClosesAndFollowsHost() {
        net.ankio.theme.ThemeSettings.init(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        val controller = org.robolectric.Robolectric.buildActivity(androidx.activity.ComponentActivity::class.java).setup()
        val activity = controller.get()
        val registry = activity.lifecycle as androidx.lifecycle.LifecycleRegistry
        val before = registry.observerCount
        val loading = net.ankio.auto.ui.utils.LoadingUtils(activity)
        loading.show("Backing up"); idle()
        org.junit.Assert.assertTrue(loading.isShowing)
        loading.setText("Restoring"); idle()
        loading.close(); idle()
        org.junit.Assert.assertFalse(loading.isShowing)
        org.junit.Assert.assertEquals(before, registry.observerCount)

        loading.show(); idle()
        org.junit.Assert.assertTrue(loading.isShowing)
        controller.pause().stop().destroy(); idle()
        org.junit.Assert.assertFalse(loading.isShowing)
    }
}
