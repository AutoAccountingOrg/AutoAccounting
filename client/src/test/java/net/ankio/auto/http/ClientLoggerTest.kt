package net.ankio.auto.http

import org.ezbook.server.log.ILogger
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ClientLoggerTest {
    @After fun reset() { ClientLogger.delegate = ClientLogger.Logcat }

    @Test fun forwardsToInjectedDelegate() {
        val seen = mutableListOf<String>()
        ClientLogger.delegate = object : ILogger {
            override fun d(msg: String, tr: Throwable?) { seen += "d:$msg" }
            override fun i(msg: String, tr: Throwable?) { seen += "i:$msg" }
            override fun w(msg: String, tr: Throwable?) { seen += "w:$msg" }
            override fun e(msg: String, tr: Throwable?) { seen += "e:$msg" }
            override fun isDebugMode() = true
        }
        ClientLogger.d("a"); ClientLogger.i("b"); ClientLogger.w("c"); ClientLogger.e("d")
        assertEquals(listOf("d:a", "i:b", "w:c", "e:d"), seen)
        assertTrue(ClientLogger.isDebugMode())
    }
}
