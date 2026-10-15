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
package net.ankio.auto.service.overlay

import android.app.Application
import androidx.compose.material3.Text
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.findViewTreeLifecycleOwner
import androidx.lifecycle.findViewTreeViewModelStoreOwner
import androidx.savedstate.findViewTreeSavedStateRegistryOwner
import androidx.test.core.app.ApplicationProvider
import net.ankio.theme.ThemeSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class OverlayComposeViewScreenTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()
    @Before fun setUp() { ThemeSettings.init(app) }

    @Test fun ownsLifecycleWithoutActivity() {
        val host = OverlayComposeView(app) { Text("x") }
        assertNotNull(host.view.findViewTreeLifecycleOwner())
        assertNotNull(host.view.findViewTreeSavedStateRegistryOwner())
        assertNotNull(host.view.findViewTreeViewModelStoreOwner())
        assertEquals(Lifecycle.State.RESUMED, host.lifecycleState)
        host.destroy()
        assertEquals(Lifecycle.State.DESTROYED, host.lifecycleState)
        host.destroy() // 幂等
    }
}
