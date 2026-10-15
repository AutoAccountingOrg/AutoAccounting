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
package net.ankio.auto.ui.activity

import android.app.Activity
import android.app.Application
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class FloatingWindowTriggerActivityTest {
    @Test fun createShortcutReturnsOcrShortcut() {
        val intent = Intent(ApplicationProvider.getApplicationContext(), FloatingWindowTriggerActivity::class.java)
            .setAction(Intent.ACTION_CREATE_SHORTCUT)
        val activity = Robolectric.buildActivity(FloatingWindowTriggerActivity::class.java, intent).setup().get()
        val shadow = shadowOf(activity)
        assertTrue(activity.isFinishing)
        assertEquals(Activity.RESULT_OK, shadow.resultCode)
        @Suppress("DEPRECATION")
        val launch = shadow.resultIntent.getParcelableExtra<Intent>(Intent.EXTRA_SHORTCUT_INTENT)
        assertNotNull(launch)
        assertEquals("OCR", launch!!.getStringExtra("intentType"))
    }
}
