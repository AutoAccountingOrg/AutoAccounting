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
package net.ankio.auto.ui.api

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import net.ankio.auto.ui.nav.AppNavigator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import net.ankio.theme.ThemeSettings
import org.junit.Before
import androidx.test.core.app.ApplicationProvider

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ComposePageScreenTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Before fun setUp() { ThemeSettings.init(ApplicationProvider.getApplicationContext<Application>()) }

    private class FakeNav : AppNavigator {
        var backs = 0
        override fun navigate(dest: Int, args: Bundle?) = Unit
        override fun back() { backs++ }
    }

    private class TestPage : ComposePage() {
        val events = mutableListOf<String>()
        val picker = registerForActivityResult(ActivityResultContracts.GetContent()) { events += "result:$it" }
        override fun onResume() { events += "resume" }
        override fun onPause() { events += "pause" }
        @Composable override fun Content() {
            androidx.compose.material3.Text(arguments?.getString("k") ?: "-")
        }
        fun up() = navigateUp()
    }

    @Test fun rendersWithArgsLifecycleAndNavigator() {
        val page = TestPage().also { it.arguments = Bundle().apply { putString("k", "hello") } }
        val nav = FakeNav()
        var show by mutableStateOf(true)
        compose.setContent { if (show) page.Render(nav) }
        compose.onNodeWithText("hello").assertExists()
        assertTrue(page.events.contains("resume"))
        assertNotNull(page.activity)
        assertEquals(compose.activity, page.requireContext())
        page.up()
        assertEquals(1, nav.backs)
        page.picker.launch("image/*") // 已绑定：不抛异常
        compose.runOnIdle { show = false }
        compose.waitForIdle()
        assertNull("离开组合后不再持有 Activity", page.activity)
    }
}
