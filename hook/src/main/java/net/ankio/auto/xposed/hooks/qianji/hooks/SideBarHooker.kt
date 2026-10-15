/*
 * Copyright (C) 2024 ankio(ankio@ankio.net)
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

import android.app.Activity
import android.content.Intent
import android.view.LayoutInflater
import android.widget.TextView
import android.widget.FrameLayout
import android.widget.LinearLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.ankio.auto.hook.BuildConfig
import net.ankio.auto.hook.R
import net.ankio.auto.xposed.core.logger.XposedLogger
import net.ankio.auto.http.LocalNetwork
import net.ankio.auto.xposed.core.api.PartHooker
import net.ankio.auto.xposed.core.hook.Hooker
import net.ankio.auto.xposed.core.ui.ViewUtils
import net.ankio.auto.xposed.core.utils.AppRuntime
import net.ankio.auto.xposed.core.utils.CoroutineUtils
import net.ankio.auto.xposed.hooks.qianji.activity.MainActivity
import net.ankio.auto.xposed.hooks.qianji.activity.MainDrawerLayout
import net.ankio.auto.xposed.hooks.qianji.tools.QianJiUi

/**
 * SideBarHooker类用于修改钱迹App的侧边栏菜单
 * 主要功能包括：
 * 1. 在侧边栏添加自动记账的入口
 * 2. 同步钱迹的数据到自动记账
 * 3. 监控服务状态并显示
 */
class SideBarHooker : PartHooker() {

    override fun hook() {
        // Hook MainActivity的onCreate方法，用于初始化菜单
        Hooker.after(
            MainActivity.clazz(),
            "onCreate",
            android.os.Bundle::class.java
        ){ param ->
            val activity = param.thisObject as Activity
            AppRuntime.attachResource(activity)
            hookMenu(activity)
        }
    }

    /**
     * 修改侧边栏菜单
     * @param activity 当前Activity
     */
    private fun hookMenu(
        activity: Activity
    ) {
        val clazz = MainDrawerLayout.clazz()
        // 只hook一次refreshAccount方法，避免重复添加菜单项
        Hooker.onceAfter(clazz, "refreshAccount") {
            val obj = it.thisObject as FrameLayout
            val linearLayout =
                ViewUtils.getViewById(
                    "com.mutangtech.qianji.R\$id",
                    obj,
                    AppRuntime.classLoader,
                    "main_drawer_content_layout"
                ) as LinearLayout
            runCatching {
                AppRuntime.attachResource(activity)
                addSettingMenu(linearLayout, activity)
            }.onFailure { e ->
                e("add menu failed", e)
            }
            true
        }
    }

    // UI工具类实例
    private val colorUtils = QianJiUi()

    /**
     * 添加设置菜单到侧边栏
     * @param linearLayout 侧边栏的布局容器
     * @param context Activity上下文
     */
    private fun addSettingMenu(
        linearLayout: LinearLayout,
        context: Activity,
    ) {
        // 获取主题相关颜色
        val mainColor = colorUtils.getMainColor(context)
        val subColor = colorUtils.getSubColor(context)
        val backgroundColor = colorUtils.getBackgroundColor(context)

        // 初始化菜单项布局
        // 注入到钱迹的 View 体系中，只能用传统布局（无 Compose 宿主）
        val menuItem = LayoutInflater.from(context).inflate(R.layout.menu_item, null)
        menuItem.setBackgroundColor(backgroundColor)
        // 启动图标属于 App 模块，库内无法直接引用，按名称从已注入的模块资源中查找
        runCatching {
            val icon = context.resources.getIdentifier("ic_launcher", "mipmap", BuildConfig.APPLICATION_ID)
            if (icon != 0) menuItem.findViewById<android.widget.ImageView>(R.id.appIcon).setImageResource(icon)
        }.onFailure { XposedLogger.e("SideBar: load icon failed", it) }

        // 设置菜单项标题和版本号
        menuItem.findViewById<TextView>(R.id.title).apply {
            text = context.getString(R.string.hook_menu_title)
            setTextColor(mainColor)
        }
        menuItem.findViewById<TextView>(R.id.version).apply {
            text = BuildConfig.VERSION_NAME
            setTextColor(subColor)
        }


        // 设置图标点击事件，打开自动记账
        menuItem.setOnClickListener {
            context.startActivity(Intent().setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .setClassName(
                    BuildConfig.APPLICATION_ID,
                    BuildConfig.APPLICATION_ID + ".ui.activity.MainActivity"
                )
            )
        }



        // 添加菜单项到侧边栏
        linearLayout.addView(menuItem)

        // 启动持续状态检查
        CoroutineUtils.withIO {
            while (true) {
                if (!menuItem.isAttachedToWindow) break
                val result = LocalNetwork.get<String>("/")
                val background =
                    if (result.isSuccess) R.drawable.status_running else R.drawable.status_stopped
                withContext(Dispatchers.Main) {
                    menuItem.findViewById<android.view.View>(R.id.serviceStatus).setBackgroundResource(background)
                }
                delay(1000) // 延迟1秒
            }
        }
    }

}