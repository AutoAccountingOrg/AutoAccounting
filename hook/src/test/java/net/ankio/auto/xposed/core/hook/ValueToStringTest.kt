package net.ankio.auto.xposed.core.hook

import net.ankio.auto.xposed.core.hook.Hooker
import org.junit.Assert.*
import org.junit.Test

/** valueToString 的纯函数逻辑测试。 */
class ValueToStringTest {

    @Test fun nullReturnsNull() {
        assertEquals("null", Hooker.valueToString(null))
    }

    @Test fun stringReturnsAsIs() {
        assertEquals("hello", Hooker.valueToString("hello"))
    }

    @Test fun listIsBracketed() {
        assertEquals("[1, 2, 3]", Hooker.valueToString(listOf(1, 2, 3)))
    }

    @Test fun setIsBraced() {
        val result = Hooker.valueToString(setOf(1, 2, 3))
        assertTrue(result.startsWith("{"))
        assertTrue(result.endsWith("}"))
        assertTrue(result.contains("1"))
    }

    @Test fun mapIsBraced() {
        val result = Hooker.valueToString(mapOf("a" to 1, "b" to 2))
        assertTrue(result.startsWith("{"))
        assertTrue(result.endsWith("}"))
        assertTrue(result.contains("a=1"))
        assertTrue(result.contains("b=2"))
    }

    @Test fun arrayIsBracketed() {
        assertEquals("[x, y]", Hooker.valueToString(arrayOf("x", "y")))
    }

    @Test fun numberReturnsAsString() {
        assertEquals("42", Hooker.valueToString(42))
        assertEquals("3.14", Hooker.valueToString(3.14))
    }

    @Test fun booleanReturnsAsString() {
        assertEquals("true", Hooker.valueToString(true))
        assertEquals("false", Hooker.valueToString(false))
    }

    @Test fun customObjectToString() {
        val obj = Any()
        val result = Hooker.valueToString(obj)
        assertTrue(result.contains("Object"))
    }
}
