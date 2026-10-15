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

import androidx.lifecycle.LifecycleObserver
import androidx.lifecycle.LifecycleOwner

/**
 * 只在“显示期间”观察宿主生命周期：[attach] 于显示时、[detach] 于关闭时调用（均幂等）。
 * 避免已关闭的弹窗/加载框作为观察者被 Activity 一直持有到销毁。
 */
class HostObservation(private val host: LifecycleOwner, private val observer: LifecycleObserver) {
    var attached = false
        private set

    fun attach() {
        if (attached) return
        host.lifecycle.addObserver(observer)
        attached = true
    }

    fun detach() {
        if (!attached) return
        host.lifecycle.removeObserver(observer)
        attached = false
    }
}
