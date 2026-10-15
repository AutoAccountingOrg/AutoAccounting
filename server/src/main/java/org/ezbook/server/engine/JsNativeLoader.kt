/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 */

package org.ezbook.server.engine

import android.os.Build

/**
 * 加载 QuickJS 所需的 so（mimalloc、quickjs-android）。
 * 被 Hook 的进程不在本 APK 内，需按模块 APK 路径显式 System.load；App 进程同样适用。
 */
object JsNativeLoader {
    val LIBS = listOf("mimalloc", "quickjs-android")

    /** 当前设备优先使用的 ABI 目录名；不支持时返回 null */
    fun abiDir(
        abis64: Array<String> = Build.SUPPORTED_64_BIT_ABIS,
        abis32: Array<String> = Build.SUPPORTED_32_BIT_ABIS,
    ): String? = when {
        "arm64-v8a" in abis64 -> "arm64"
        "x86_64" in abis64 -> "x86_64"
        "armeabi-v7a" in abis32 -> "arm"
        "x86" in abis32 -> "x86"
        else -> null
    }

    /** 由 APK 路径（…/base.apk）推出 so 目录，以 / 结尾 */
    fun soDir(apkPath: String, abi: String): String = apkPath.replace("/base.apk", "") + "/lib/$abi/"

    /** @return 实际使用的 so 目录；架构不支持时返回 null */
    fun load(apkPath: String, log: (String, Throwable?) -> Unit = { _, _ -> }): String? {
        val abi = abiDir() ?: run {
            log("JsEngine: unsupported arch", null)
            return null
        }
        val dir = soDir(apkPath, abi)
        LIBS.forEach { name ->
            runCatching { System.load("${dir}lib$name.so") }
                .onSuccess { log("Load $name success", null) }
                .onFailure { log("Load $name failed : $it", it) }
        }
        return dir
    }
}
