package org.ezbook.server.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class JsNativeLoaderTest {
    @Test fun abiPreference() {
        assertEquals("arm64", JsNativeLoader.abiDir(arrayOf("arm64-v8a", "x86_64"), arrayOf("armeabi-v7a")))
        assertEquals("x86_64", JsNativeLoader.abiDir(arrayOf("x86_64"), arrayOf("x86")))
        assertEquals("arm", JsNativeLoader.abiDir(emptyArray(), arrayOf("armeabi-v7a")))
        assertNull(JsNativeLoader.abiDir(emptyArray(), arrayOf("mips")))
    }

    @Test fun soDirFromApkPath() {
        assertEquals("/data/app/x/net.ankio.auto-1/lib/arm64/",
            JsNativeLoader.soDir("/data/app/x/net.ankio.auto-1/base.apk", "arm64"))
    }
}
