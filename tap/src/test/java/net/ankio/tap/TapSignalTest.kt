package net.ankio.tap

import net.ankio.tap.columbus.sensors.Highpass1C
import net.ankio.tap.columbus.sensors.Lowpass1C
import net.ankio.tap.columbus.sensors.PeakDetector
import net.ankio.tap.columbus.sensors.TapRT
import net.ankio.tap.columbus.sensors.TfClassifier
import net.ankio.tap.samsung.DataQueue
import net.ankio.tap.samsung.SensorEventProcessor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sqrt

/** 背部敲击检测的信号处理部分（滤波、峰值、统计、双击时序、完整流水线） */
class TapSignalTest {
    @Test fun dataQueueTracksMeanStdFifoAndWraps() {
        val q = DataQueue()
        val values = (1..10).map { it.toFloat() }
        values.forEach { q.enqueue(it, true) }
        assertEquals(5.5f, q.mean, 1e-4f)
        val std = sqrt(values.map { (it - 5.5f) * (it - 5.5f) }.average()).toFloat()
        assertEquals(std, q.std, 1e-3f)
        assertEquals(10f, q.newestElement)
        assertEquals(1f, q.getValueAt(0))
        q.dequeue(true)
        assertEquals(6f, q.mean, 1e-4f)
        // 环形缓冲：写满 400 后出队再入队
        q.reset()
        repeat(400) { q.enqueue(it.toFloat()) }
        assertTrue(q.checkIfFull()); assertFalse(q.checkIfNotFull())
        assertEquals(0f, q.dequeue())
        q.enqueue(999f)
        assertEquals(999f, q.newestElement)
        assertEquals(1f, q.getValueAt(0))
    }

    @Test fun dataQueueStdNeverNaNForConstantSignal() {
        val q = DataQueue()
        repeat(400) { q.enqueue(0.1f, true) }
        repeat(300) { q.dequeue(true); q.enqueue(0.1f, true) }
        assertFalse("std 不应为 NaN", q.std.isNaN())
        assertEquals(0f, q.std, 1e-3f)
    }

    @Test fun filters() {
        val hp = Highpass1C().apply { setPara(0.5f); init(1f) }
        var y = 0f
        repeat(50) { y = hp.update(1f) }
        assertEquals("高通去除直流", 0f, y, 1e-4f)
        assertTrue("高通保留阶跃", hp.update(3f) > 0.5f)
        val lp = Lowpass1C().apply { setPara(0.2f); init(0f) }
        repeat(100) { y = lp.update(2f) }
        assertEquals("低通收敛到输入", 2f, y, 1e-3f)
    }

    @Test fun peakDetectorTracksMajorPeakPosition() {
        val p = PeakDetector().apply { setWindowSize(20); setMinNoiseTolerate(0.05f) }
        repeat(10) { p.update(0f) }
        assertTrue("无峰时索引为负", p.getIdMajorPeak() < 0)
        p.update(1f)
        assertEquals(19, p.getIdMajorPeak())
        repeat(5) { p.update(0f) }
        assertEquals("峰值随窗口移动", 14, p.getIdMajorPeak())
        p.update(0.5f) // 较小的峰不替换主峰
        assertEquals(13, p.getIdMajorPeak())
    }

    /** 允许测试直接注入 Back 敲击时间戳并替换分类器 */
    private class TestRT(classifier: TfClassifier? = null) : TapRT(160_000_000L) {
        init {
            classifier?.let { _tflite = it }
            // 与 TapBackDetector.applyHybridColumbusInit 一致
            getLowpassKey().setPara(0.2f)
            getHighpassKey().setPara(0.2f)
            getPositivePeakDetector().setMinNoiseTolerate(0.05f)
            getPositivePeakDetector().setWindowSize(0x40)
        }
        fun addBackTap(t: Long) = _tBackTapTimestamps.addLast(t)
    }

    @Test fun doubleTapTimingWindow() {
        val ms = 1_000_000L
        val rt = TestRT()
        assertEquals(0, rt.checkDoubleTapTiming(0))
        rt.addBackTap(1000 * ms); rt.addBackTap(1250 * ms)
        assertEquals("间隔 250ms 构成双击", 2, rt.checkDoubleTapTiming(1300 * ms))
        rt.addBackTap(2000 * ms); rt.addBackTap(2050 * ms)
        assertEquals("间隔 50ms 过短，仅候选", 1, rt.checkDoubleTapTiming(2060 * ms))
        rt.addBackTap(3000 * ms)
        assertEquals("超过 500ms 的旧敲击被丢弃", 0, rt.checkDoubleTapTiming(4000 * ms))
    }

    private class CountingClassifier : TfClassifier() {
        var calls = 0
        override fun predict(input: ArrayList<Float>, size: Int): ArrayList<ArrayList<Float>> {
            calls++
            // 7 类，Back 概率最高
            return arrayListOf(arrayListOf(0f, 0.9f, 0f, 0f, 0f, 0f, 0.1f))
        }
    }

    /** 400Hz 加速度 + 陀螺仪，在指定时刻注入 z 轴尖峰 */
    private fun feed(rt: TapRT, spikesMs: List<Long>, heuristic: Boolean, durationMs: Long = 1500) {
        val dtNs = 2_500_000L
        var t = 1_000_000_000L
        val end = t + durationMs * 1_000_000L
        while (t < end) {
            val ms = (t - 1_000_000_000L) / 1_000_000L
            val spike = spikesMs.any { ms in it..(it + 5) }
            val z = 9.8f + if (spike) 6f else 0f
            rt.updateData(1, 0.01f, 0.02f, z, t, dtNs, heuristic)
            rt.updateData(4, 0f, 0f, if (spike) 2f else 0f, t + 1000, dtNs, heuristic)
            t += dtNs
        }
    }

    @Test fun mlPipelineInvokesClassifierOnlyForTaps() {
        val flat = CountingClassifier()
        TestRT(flat).apply { reset(false); feed(this, emptyList(), heuristic = false) }
        assertEquals("平稳信号不触发推理", 0, flat.calls)
        val tapped = CountingClassifier()
        TestRT(tapped).apply { reset(false); feed(this, listOf(400L, 650L), heuristic = false) }
        assertTrue("敲击尖峰应触发推理", tapped.calls > 0)
    }

    @Test fun heuristicPipelineAndSamsungProcessorRunWithoutNaN() {
        TestRT().apply { reset(false); feed(this, listOf(400L, 650L), heuristic = true) }
        val p = SensorEventProcessor(1.0f)
        p.reset()
        val dtNs = 2_500_000L
        var t = 1_000_000_000L
        repeat(600) { i ->
            val spike = i in 200..202 || i in 300..302
            p.updateData(1, 0f, 0f, 9.8f + if (spike) 8f else 0f, t, dtNs)
            p.updateData(4, 0f, 0f, 0f, t + 500, dtNs)
            t += dtNs
        }
        assertFalse(SensorEventProcessor.az.mean.isNaN())
        assertTrue("尖峰应被识别为主峰", SensorEventProcessor.hasMajorPeak || SensorEventProcessor.timestamp > 0)
    }
}
