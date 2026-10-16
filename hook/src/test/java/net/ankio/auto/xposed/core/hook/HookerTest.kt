package net.ankio.auto.xposed.core.hook

import de.robv.android.xposed.XposedBridge
import net.ankio.auto.xposed.core.hook.Hooker.callOriginalMethod
import net.ankio.auto.xposed.core.utils.AppRuntime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** 宿主替身 */
class Host {
    var calls = 0
    fun pay(amount: Int, who: String): String { calls++; return "$who:$amount" }
    fun pay(amount: Int): String { calls++; return "anon:$amount" }
    fun tick(): Int { calls++; return calls }
}

/** Hooker 基于假 Xposed 运行时（测试源中的 de.robv.android.xposed 替身）验证 Hook 语义 */
class HookerTest {
    private val pay2 = Host::class.java.getDeclaredMethod("pay", Int::class.javaPrimitiveType, String::class.java)
    private val pay1 = Host::class.java.getDeclaredMethod("pay", Int::class.javaPrimitiveType)
    private val tick = Host::class.java.getDeclaredMethod("tick")

    @Before fun reset() {
        XposedBridge.reset()
        AppRuntime.classLoader = javaClass.classLoader!!
    }

    @Test fun beforeAndAfterTargetTheExactOverload() {
        val h = Host()
        val seen = mutableListOf<String>()
        Hooker.before(Host::class.java, "pay", Int::class.javaPrimitiveType!!, String::class.java) { p ->
            seen += "before:${p.args[0]}"; p.args[0] = (p.args[0] as Int) * 2
        }
        Hooker.after(Host::class.java.name, "pay", Int::class.javaPrimitiveType!!, "java.lang.String") { p ->
            seen += "after:${p.result}"; p.result = (p.result as String).uppercase()
        }
        assertEquals("BOB:20", XposedBridge.invoke(pay2, h, 10, "bob"))
        assertEquals(listOf("before:10", "after:bob:20"), seen)
        assertEquals("other overload untouched", "anon:5", XposedBridge.invoke(pay1, h, 5))
    }

    @Test fun beforeCanShortCircuitAndCallOriginal() {
        val h = Host()
        Hooker.before(Host::class.java, "tick") { p -> p.result = 99 }
        assertEquals(99, XposedBridge.invoke(tick, h))
        assertEquals("original skipped", 0, h.calls)
        XposedBridge.reset()
        var orig: Any? = null
        Hooker.after(Host::class.java, "tick") { p -> orig = p.callOriginalMethod() }
        assertEquals(1, XposedBridge.invoke(tick, h)); assertEquals(2, orig)
    }

    @Test fun onceHooksUnhookAfterReturningTrue() {
        val h = Host()
        var n = 0
        Hooker.onceAfter(Host::class.java, "tick") { n++; n >= 2 }
        repeat(4) { XposedBridge.invoke(tick, h) }
        assertEquals("fires until it returns true, then removed", 2, n)

        var b = 0
        Hooker.onceBefore(Host::class.java, "tick") { b++; true }
        Hooker.onceBefore(Host::class.java, "tick") { b += 10; true }  // 同键重挂替换旧回调
        repeat(3) { XposedBridge.invoke(tick, h) }
        assertEquals(10, b)

        var c = 0
        Hooker.onceAfterNoParams(Host::class.java.name, "pay") { c++ }
        XposedBridge.invoke(pay1, h, 1); XposedBridge.invoke(pay1, h, 1); XposedBridge.invoke(pay2, h, 1, "x")
        assertEquals("each overload once", 2, c)
    }

    @Test fun bulkHooksReplaceAndErrors() {
        val h = Host()
        val names = mutableListOf<String>()
        Hooker.allMethodsEqBefore(Host::class.java, "pay") { _, m -> names += m.parameterCount.toString() }
        XposedBridge.invoke(pay1, h, 1); XposedBridge.invoke(pay2, h, 1, "a")
        assertEquals(listOf("1", "2"), names)
        XposedBridge.reset()
        val all = mutableSetOf<String>()
        Hooker.allMethodsAfter(Host::class.java) { _, m -> all += m.name }
        XposedBridge.invoke(tick, h)
        assertEquals(setOf("tick"), all)

        XposedBridge.reset()
        Hooker.replaceReturn(Host::class.java.name, "tick", 7)
        assertEquals(7, XposedBridge.invoke(tick, h))
        Hooker.replace(Host::class.java, "pay", Int::class.javaPrimitiveType!!) { }
        assertEquals("no Unit leaks into host", null, XposedBridge.invoke(pay1, h, 3))
        XposedBridge.reset()
        Hooker.replace(Host::class.java, "pay", Int::class.javaPrimitiveType!!) { p -> p.result = "r${p.args[0]}" }
        assertEquals("r3", XposedBridge.invoke(pay1, h, 3))

        // 不存在的类/参数类型只记录错误，不抛出
        Hooker.after("no.such.Clazz", "x") { }
        Hooker.before(Host::class.java.name, "pay", "no.such.Type") { }
        Hooker.after(Host::class.java.name, "pay", 42) { }
        assertTrue(XposedBridge.HOOKS.values.flatten().size <= 2)
    }

    @Test fun valueToStringFormatsCollections() {
        assertEquals("[1, 2]", Hooker.valueToString(arrayOf(1, 2)))
        assertEquals("[a]", Hooker.valueToString(listOf("a")))
        assertEquals("{x}", Hooker.valueToString(setOf("x")))
        assertEquals("{k=v}", Hooker.valueToString(mapOf("k" to "v")))
        assertEquals("null", Hooker.valueToString(null))
    }
}
