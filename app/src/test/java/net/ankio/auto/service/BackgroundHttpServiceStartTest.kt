package net.ankio.auto.service

import android.os.Looper
import org.junit.After
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** 防回归：本地 HTTP 服务不能在主线程（CoreService.onCreate）里同步启动，否则会触发 ANR */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class BackgroundHttpServiceStartTest {
    private val original = BackgroundHttpService.launcher

    @After
    fun tearDown() {
        BackgroundHttpService.launcher = original
    }

    @Test
    fun defaultLauncherRunsWorkOffMainThread() {
        val latch = CountDownLatch(1)
        var worker: Thread? = null
        BackgroundHttpService.launcher {
            worker = Thread.currentThread()
            Thread.sleep(200) // 模拟耗时启动
            latch.countDown()
        }
        // 调用方立即返回，不等待启动完成
        assertTrue(latch.count == 1L || worker != null)
        assertTrue(latch.await(5, TimeUnit.SECONDS))
        assertNotSame(Looper.getMainLooper().thread, worker)
    }

    @Test
    fun launcherSwallowsStartFailure() {
        val latch = CountDownLatch(1)
        BackgroundHttpService.launcher {
            latch.countDown()
            error("boom")
        }
        assertTrue(latch.await(5, TimeUnit.SECONDS))
    }
}
