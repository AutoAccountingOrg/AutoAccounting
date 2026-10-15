/*
 * Copyright (C) 2026 ankio(ankio@ankio.net)
 * Licensed under the Apache License, Version 3.0 (the "License");
 */

package net.ankio.auto.http

import android.util.Log
import org.ezbook.server.log.ILogger

/**
 * 客户端日志：默认写 logcat，宿主（App / Xposed）启动时注入自己的实现。
 * 不能直接依赖 App 的 Logger——它本身通过 LogAPI 上报，会形成循环依赖。
 */
object ClientLogger : ILogger {
    @Volatile
    var delegate: ILogger = Logcat

    override fun d(msg: String, tr: Throwable?) = delegate.d(msg, tr)
    override fun i(msg: String, tr: Throwable?) = delegate.i(msg, tr)
    override fun w(msg: String, tr: Throwable?) = delegate.w(msg, tr)
    override fun e(msg: String, tr: Throwable?) = delegate.e(msg, tr)
    override fun isDebugMode(): Boolean = delegate.isDebugMode()

    object Logcat : ILogger {
        private const val TAG = "AutoClient"
        override fun d(msg: String, tr: Throwable?) { Log.d(TAG, msg, tr) }
        override fun i(msg: String, tr: Throwable?) { Log.i(TAG, msg, tr) }
        override fun w(msg: String, tr: Throwable?) { Log.w(TAG, msg, tr) }
        override fun e(msg: String, tr: Throwable?) { Log.e(TAG, msg, tr) }
        override fun isDebugMode(): Boolean = false
    }
}

/** 客户端配置，由宿主在启动时写入 */
object ClientConfig {
    /** User-Agent 中的版本号 */
    @Volatile
    var versionCode: Int = 0
}
