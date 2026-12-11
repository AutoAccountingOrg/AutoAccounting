package net.ankio.ocr

import org.junit.Test
import org.junit.Assert.*

/** OcrProcessor 状态管理测试（不依赖 native PaddleOCR 引擎）。 */
class OcrProcessorStateTest {

    @Test fun debugDefaultIsFalse() {
        val processor = OcrProcessor()
        assertEquals(false, processor.debugEnabled)
        // debug() 应写入同一状态
        processor.debug(true)
        assertEquals(true, processor.debugEnabled)
    }

    @Test fun logSinkDefaultIsNull() {
        val processor = OcrProcessor()
        assertNull("logSink should be null by default", processor.logSink)
        // log() 注册后应非空
        processor.log { _, _ -> }
        assertNotNull(processor.logSink)
    }

    @Test fun closeDelegatesToRelease() {
        // 验证 close() 行为与 release() 一致：都可以安全调用
        val processor = OcrProcessor()
        processor.close()
        // close 后可再次调用 release/close，不应抛异常
        processor.release()
        processor.close()
    }

    @Test fun releaseIsIdempotent() {
        val processor = OcrProcessor()
        processor.release()
        processor.release()
        processor.release()
        // 多次 release 不应抛异常
    }
}
