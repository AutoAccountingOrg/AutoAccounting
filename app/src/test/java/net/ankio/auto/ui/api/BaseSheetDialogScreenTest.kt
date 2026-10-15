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
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.ComposeView
import androidx.test.core.app.ApplicationProvider
import net.ankio.theme.ThemeSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper

/** 真正 show 一个底部弹窗：内容可组合、关闭后释放（防 ComposeView.Content 递归、观察者泄漏回归） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BaseSheetDialogScreenTest {
    @Before fun setUp() { ThemeSettings.init(ApplicationProvider.getApplicationContext<Application>()) }

    class TestSheet(context: Context) : ComposeSheetDialog(context) {
        var composed = 0
        override fun chromeStyle() = ChromeStyle(round = true, background = Color.White)
        @Composable override fun Content() { composed++; Text("sheet body") }
    }

    @Test fun showComposesDialogContentAndDismissReleases() {
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        val sheet = TestSheet(activity)
        sheet.show()
        shadowOf(Looper.getMainLooper()).idle()
        assertTrue(sheet.isShowing)
        assertTrue("应组合弹窗自身的 Content", sheet.composed > 0)
        val observers = (activity.lifecycle as androidx.lifecycle.LifecycleRegistry).observerCount
        sheet.dismiss()
        shadowOf(Looper.getMainLooper()).idle()
        assertFalse(sheet.isShowing)
        assertTrue((activity.lifecycle as androidx.lifecycle.LifecycleRegistry).observerCount < observers)
    }
}
