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
package net.ankio.auto.xposed.hooks.qianji.hooks

import android.app.Application
import android.view.LayoutInflater
import android.view.View
import android.widget.TextView
import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.hook.R
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** SideBarHooker 通过 findViewById 访问的控件必须存在于 menu_item 布局 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class SideBarMenuItemTest {
    @Test fun menuItemExposesExpectedViews() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        ctx.setTheme(android.R.style.Theme_Material_Light)
        val v = LayoutInflater.from(ctx).inflate(R.layout.menu_item, null)
        assertNotNull(v.findViewById<TextView>(R.id.title))
        assertNotNull(v.findViewById<TextView>(R.id.version))
        assertNotNull(v.findViewById<View>(R.id.serviceStatus))
        assertNotNull(v.findViewById<android.widget.ImageView>(R.id.appIcon))
    }

    @Test fun recommendedScopeCoversCoreApps() {
        val ctx = ApplicationProvider.getApplicationContext<Application>()
        val scope = ctx.resources.getStringArray(R.array.xposed_scope).toSet()
        val expected = setOf("android", net.ankio.auto.hook.BuildConfig.APPLICATION_ID, "com.mutangtech.qianji",
            "com.android.phone", "com.tencent.mm", "com.eg.android.AlipayGphone")
        org.junit.Assert.assertTrue("missing: ${expected - scope}", scope.containsAll(expected))
    }
}
