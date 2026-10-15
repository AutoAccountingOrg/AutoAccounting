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
package net.ankio.auto.ui.theme

import android.app.Application
import android.graphics.Color
import androidx.test.core.app.ApplicationProvider
import com.google.android.material.color.MaterialColors
import com.google.android.material.elevation.SurfaceColors
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import com.google.android.material.R as MaterialR

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class DynamicColorsTest {
    private val app get() = ApplicationProvider.getApplicationContext<Application>()

    @org.junit.Before fun setUp() { net.ankio.theme.ThemeSettings.init(app) }

    @Test fun themedAppResolvesSurface() {
        val c = MaterialColors.getColor(DynamicColors.themedApp(app), MaterialR.attr.colorSurface, Color.TRANSPARENT)
        assertNotEquals(0, Color.alpha(c))
    }

    @Test fun sheetSurfaceColorIsOpaque() {
        val c = SurfaceColors.SURFACE_3.getColor(DynamicColors.themedApp(app))
        assertNotEquals(0, Color.alpha(c))
    }
}
