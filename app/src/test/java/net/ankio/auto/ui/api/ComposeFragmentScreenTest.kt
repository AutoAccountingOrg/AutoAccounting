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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.fragment.app.FragmentActivity
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

class ProbeFragment : ComposeFragment() {
    var calls = 0
    @Composable override fun Content() { SideEffect { calls++ } }
}

/** 回归：ComposeView.apply 内的 Content() 曾解析为 ComposeView.Content，导致无限递归 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class ComposeFragmentScreenTest {
    @Test fun hostsSubclassContent() {
        net.ankio.theme.ThemeSettings.init(androidx.test.core.app.ApplicationProvider.getApplicationContext())
        val activity = Robolectric.buildActivity(FragmentActivity::class.java).setup().get()
        val f = ProbeFragment()
        activity.supportFragmentManager.beginTransaction().add(android.R.id.content, f).commitNow()
        ShadowLooper.idleMainLooper()
        assertEquals(1, f.calls)
    }
}
