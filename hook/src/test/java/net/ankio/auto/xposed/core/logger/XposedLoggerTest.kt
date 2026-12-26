package net.ankio.auto.xposed.core.logger

import net.ankio.xposed.lib.log.Logger
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** 日志里的「文件:行号」必须指向真正的调用方，而不是转发层 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class XposedLoggerTest {
    private val printed = mutableListOf<String>()

    @Before fun setUp() {
        XposedLogger.extendLoggerPrinter = { printed += it }
        Logger.install(XposedLogger.libLogger)
    }

    @After fun tearDown() {
        XposedLogger.extendLoggerPrinter = null
    }

    private fun assertCallerIsThisTest() =
        assertTrue(printed.toString(), printed.single().contains("(XposedLoggerTest.kt:"))

    @Test fun hostLogPointsToCaller() {
        XposedLogger.e("boom")
        assertCallerIsThisTest()
    }

    @Test fun libraryLogPointsToCaller() {
        Logger.e("boom")
        assertCallerIsThisTest()
    }

    @Test fun libraryThrowableLogPointsToCaller() {
        Logger.e(IllegalStateException("boom"))
        assertCallerIsThisTest()
    }
}
