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
import androidx.compose.runtime.Composable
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
import android.view.WindowManager
import androidx.lifecycle.LifecycleService
import net.ankio.theme.AnkioTheme
import net.ankio.theme.compat.ThemeText
import org.junit.Assert.assertEquals

/** 真正 show 一个底部弹窗：内容可组合、关闭后释放（防 ComposeView.Content 递归、观察者泄漏回归） */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class BaseSheetDialogScreenTest {
    @Before fun setUp() { ThemeSettings.init(ApplicationProvider.getApplicationContext<Application>()) }

    class TestSheet(context: Context) : ComposeSheetDialog(context) {
        var composed = 0
        var dismissed = 0
        init { setOnDismiss { dismissed++ } }
        override fun roundStyle() = true
        @Composable override fun Content() {
            composed++
            ThemeText("sheet body", AnkioTheme.textStyles.body1, AnkioTheme.colorScheme.onSurface)
        }
    }

    class HostService : LifecycleService()

    private fun idle() = repeat(20) { shadowOf(Looper.getMainLooper()).idleFor(java.time.Duration.ofMillis(100)) }
    private fun activity() = Robolectric.buildActivity(ComponentActivity::class.java).setup()

    @Test fun showComposesDialogContentAndDismissReleases() {
        val activity = activity().get()
        val sheet = TestSheet(activity)
        val before = (activity.lifecycle as androidx.lifecycle.LifecycleRegistry).observerCount
        sheet.show()
        idle()
        assertTrue(sheet.isShowing)
        assertTrue("应组合弹窗自身的 Content", sheet.composed > 0)
        assertEquals(WindowManager.LayoutParams.TYPE_APPLICATION, sheet.windowType)
        sheet.dismiss()
        idle()
        assertFalse(sheet.isShowing)
        assertEquals(1, sheet.dismissed)
        assertEquals(before, (activity.lifecycle as androidx.lifecycle.LifecycleRegistry).observerCount)
    }

    @Test fun backDismissesOnlyWhenCancelable() {
        val activity = activity().get()
        val locked = TestSheet(activity)
        locked.show(cancel = false); idle()
        locked.pressBack(); idle()
        assertTrue(locked.isShowing)
        locked.dismiss(); idle()

        val sheet = TestSheet(activity)
        sheet.show(cancel = true); idle()
        sheet.pressBack(); idle()
        assertFalse(sheet.isShowing)
    }

    @Test fun hostDestroyClosesSheet() {
        val controller = activity()
        val sheet = TestSheet(controller.get())
        sheet.show(); idle()
        controller.pause().stop().destroy(); idle()
        assertFalse(sheet.isShowing)
    }

    @Test fun serviceHostUsesOverlayWindow() {
        val service = Robolectric.buildService(HostService::class.java).create().get()
        val sheet = TestSheet(service)
        assertEquals(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, sheet.windowType)
    }
}
