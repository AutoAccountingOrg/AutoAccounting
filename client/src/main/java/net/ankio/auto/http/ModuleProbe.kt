/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 */

package net.ankio.auto.http

/**
 * Xposed 模块激活探测：此处固定返回 false，模块生效时由钩子把返回值替换为 true。
 * 混淆时须保留（见 consumer-rules.pro）。
 */
object ModuleProbe {
    @JvmStatic
    fun active(): Boolean = false
}

/** Xposed 作用域内（被 Hook）的包名，供 App 侧使用而无需引用钩子代码 */
object ModuleScope {
    const val ANDROID = "android"

    /** 第三方 / 系统应用（不含 android 与本 App 自身） */
    val HOOKED_APPS: Set<String> = setOf(
        "com.mutangtech.qianji",
        "com.tencent.mm",
        "com.eg.android.AlipayGphone",
        "com.android.phone",
        "com.android.bluetooth",
    )
}
