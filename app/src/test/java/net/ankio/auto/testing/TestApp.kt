package net.ankio.auto.testing

import net.ankio.auto.App
import net.ankio.auto.autoApp

/** 单测用 Application：只设置全局实例，跳过 MMKV/许可证等初始化 */
class TestApp : App() {
    override fun onCreate() {
        autoApp = this
    }
}
