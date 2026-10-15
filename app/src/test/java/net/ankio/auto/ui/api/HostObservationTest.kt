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

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HostObservationTest {
    private class Host : LifecycleOwner {
        val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
        override val lifecycle: Lifecycle get() = registry
    }

    @Test fun attachDetachIsIdempotentAndReleasesObserver() {
        val host = Host()
        val obs = HostObservation(host, object : DefaultLifecycleObserver {})
        assertEquals(0, host.registry.observerCount)
        obs.attach(); obs.attach()
        assertEquals(1, host.registry.observerCount)
        assertTrue(obs.attached)
        obs.detach(); obs.detach()
        assertEquals("关闭后不再被宿主持有", 0, host.registry.observerCount)
        assertFalse(obs.attached)
    }

    @Test fun destroyCallbackStillDeliveredWhileAttached() {
        val host = Host()
        var destroyed = false
        val obs = HostObservation(host, object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) { destroyed = true }
        })
        obs.attach()
        host.registry.currentState = Lifecycle.State.DESTROYED
        assertTrue(destroyed)
    }
}
