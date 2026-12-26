/*
 * Copyright (C) 2025 ankio(ankio@ankio.net)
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

package net.ankio.auto.service.overlay

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.PixelFormat
import android.os.CountDownTimer
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import net.ankio.auto.storage.Logger
import net.ankio.auto.utils.BillTool
import net.ankio.auto.utils.PrefManager
import org.ezbook.server.db.model.BillInfoModel

/**
 * 浮动提示视图控制器
 *
 * 职责：
 * - 负责浮窗的构建、展示、交互与销毁（内容为 Compose：[FloatTipContent]）
 * - 对外暴露事件回调：点击、长按、超时
 *
 * 设计：
 * - 保持最少状态：仅持有 Compose 宿主、窗口参数与计时器
 * - 不关心业务决策，由上层通过回调处理
 */
class FloatingTip(
    private val context: Context,
    private val windowManager: WindowManager
) {
    /** 当前浮窗（未显示时为 null） */
    private var host: OverlayComposeView? = null
    private var state: FloatTipState? = null

    /** 计时器：控制超时自动触发 */
    private var countDownTimer: CountDownTimer? = null

    /** 当前动画对象，用于取消 */
    private var currentAnimator: ValueAnimator? = null

    /**
     * 浮窗事件类型
     */
    sealed interface Event {
        data object Click : Event
        data object LongClick : Event
        data object Timeout : Event
    }

    /** 浮窗是否正在显示 */
    fun isVisible(): Boolean = host?.view?.isAttachedToWindow == true

    private fun modelOf(bill: BillInfoModel, position: TipPosition) =
        floatTipModel(bill, position, BillTool.getColor(bill.type), PrefManager.featureAssetManage)

    /**
     * 更新浮窗展示内容（用于重复账单合并时刷新显示）
     */
    fun updateContent(bill: BillInfoModel) {
        val s = state ?: return
        if (!isVisible()) return
        Logger.d("Update floating tip: bill=${bill.id}")
        s.model = modelOf(bill, s.position)
    }

    /**
     * 展示浮窗
     *
     * @param bill 账单信息
     * @param onEvent 事件回调（点击、长按、超时）
     */
    fun show(bill: BillInfoModel, onEvent: (Event) -> Unit) {
        Logger.d("Show floating tip: bill=${bill.id}")
        dismiss()

        val position = TipPosition.of(PrefManager.floatGravityPosition)
        val totalSeconds = PrefManager.floatTimeoutOff
        val totalMillis = totalSeconds * 1000L
        val tipState = FloatTipState(modelOf(bill, position), position, totalSeconds)
        state = tipState

        fun finish(event: Event) {
            countDownTimer?.cancel()
            dismiss()
            onEvent(event)
        }

        val created = OverlayComposeView(context) {
            FloatTipContent(
                tipState,
                onClick = { Logger.d("Floating tip clicked"); finish(Event.Click) },
                onLongClick = { Logger.d("Floating tip long-clicked"); finish(Event.LongClick) },
            )
        }
        host = created
        val view = created.view.apply { visibility = View.INVISIBLE }

        countDownTimer?.cancel()
        countDownTimer = object : CountDownTimer(totalMillis, 100) {
            override fun onTick(millisUntilFinished: Long) {
                tipState.secondsLeft = (millisUntilFinished / 1000).toInt()
                tipState.fraction = millisUntilFinished.toFloat() / totalMillis
            }

            override fun onFinish() {
                Logger.d("Countdown finished, show editor")
                finish(Event.Timeout)
            }
        }

        val top = position == TipPosition.TOP
        val params = WindowManager.LayoutParams(
            if (top) WindowManager.LayoutParams.MATCH_PARENT else WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = when (position) {
                TipPosition.RIGHT -> Gravity.CENTER or Gravity.END
                TipPosition.TOP -> Gravity.CENTER_HORIZONTAL or Gravity.TOP
                TipPosition.LEFT -> Gravity.CENTER or Gravity.START
            }
            x = 0
            y = if (top) 0 else -120
        }

        try {
            windowManager.addView(view, params)
            view.post {
                if (host !== created) return@post
                // Compose 按内容自适应尺寸，只需从屏幕外滑入
                val screenWidth = context.resources.displayMetrics.widthPixels
                val (startValue, endValue, isXAxis) = when (position) {
                    TipPosition.TOP -> Triple(-view.height.coerceAtLeast(100).toFloat(), params.y.toFloat(), false)
                    TipPosition.RIGHT -> Triple(screenWidth.toFloat(), params.x.toFloat(), true)
                    TipPosition.LEFT -> Triple(-view.width.coerceAtLeast(100).toFloat(), params.x.toFloat(), true)
                }
                if (isXAxis) params.x = startValue.toInt() else params.y = startValue.toInt()
                windowManager.updateViewLayout(view, params)

                currentAnimator?.cancel()
                currentAnimator = ValueAnimator.ofFloat(startValue, endValue).apply {
                    duration = 300
                    interpolator = DecelerateInterpolator()
                    addUpdateListener { a ->
                        if (!view.isAttachedToWindow) return@addUpdateListener
                        val v = (a.animatedValue as Float).toInt()
                        if (isXAxis) params.x = v else params.y = v
                        windowManager.updateViewLayout(view, params)
                    }
                    start()
                }

                view.visibility = View.VISIBLE
                countDownTimer?.start()
                Logger.d("Floating tip window shown")
            }
        } catch (e: Exception) {
            Logger.e("Failed to add floating tip window", e)
            dismiss()
            // 失败时视为超时路径：直接回调上层使用其既有策略
            onEvent(Event.Timeout)
        }
    }

    /**
     * 关闭浮窗
     */
    fun dismiss() {
        currentAnimator?.cancel()
        currentAnimator = null
        val created = host ?: return
        host = null
        state = null
        runCatching {
            if (created.view.isAttachedToWindow) {
                windowManager.removeViewImmediate(created.view)
                Logger.d("Floating tip window removed")
            }
        }.onFailure { Logger.w("Failed to remove floating tip window: ${it.message}") }
        created.destroy()
    }

    /**
     * 销毁资源：取消计时器和动画，并移除视图
     */
    fun destroy() {
        countDownTimer?.cancel()
        countDownTimer = null
        dismiss()
    }
}
