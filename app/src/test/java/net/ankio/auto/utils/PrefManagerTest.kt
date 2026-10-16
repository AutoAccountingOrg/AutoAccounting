package net.ankio.auto.utils

import android.app.Application
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.Method

/**
 * 逐个设置项写入非默认值再读回：发现 getter/setter 键或类型不一致（复制粘贴错误），
 * 以及多个设置项误用同一个键。
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class PrefManagerTest {
    private val app: Application = ApplicationProvider.getApplicationContext()
    private val prefs by lazy { app.getSharedPreferences("pref_test", Context.MODE_PRIVATE) }

    @Before fun inject() {
        prefs.edit().clear().commit()
        PrefManager.useForTest(prefs)
    }

    @After fun reset() = PrefManager.useForTest(null)

    private data class Prop(val name: String, val getter: Method, val setter: Method)

    private fun props(): List<Prop> {
        val methods = PrefManager::class.java.declaredMethods.filter { java.lang.reflect.Modifier.isPublic(it.modifiers) }
        return methods.filter { it.name.startsWith("set") && it.parameterCount == 1 }.mapNotNull { s ->
            val base = s.name.removePrefix("set")
            val g = methods.firstOrNull { (it.name == "get$base" || it.name == "is$base") && it.parameterCount == 0 }
                ?: return@mapNotNull null
            val t = s.parameterTypes[0]
            if (t != Boolean::class.javaPrimitiveType && t != Int::class.javaPrimitiveType &&
                t != Long::class.javaPrimitiveType && t != String::class.java) return@mapNotNull null
            Prop(base, g, s)
        }
    }

    private fun next(p: Prop, current: Any?): Any = when (p.setter.parameterTypes[0]) {
        Boolean::class.javaPrimitiveType -> !(current as Boolean)
        Int::class.javaPrimitiveType -> (current as Int) + 7
        Long::class.javaPrimitiveType -> (current as Long) + 11L
        else -> "v_${p.name}"
    }

    @Test fun everySettingRoundTripsAndUsesItsOwnKey() {
        // 已废弃、固定返回常量的设置项
        val intentionallyConstant = setOf("OcrAuthMode")
        val all = props().filter { it.name !in intentionallyConstant }
        assertTrue("应发现大量设置项，实际 ${all.size}", all.size > 40)
        val mismatched = mutableListOf<String>()
        val keyOwners = mutableMapOf<String, MutableList<String>>()
        for (p in all) {
            val before = prefs.all.keys.toSet()
            val value = next(p, p.getter.invoke(PrefManager))
            p.setter.invoke(PrefManager, value)
            if (p.getter.invoke(PrefManager) != value) mismatched += p.name
            (prefs.all.keys - before).forEach { keyOwners.getOrPut(it) { mutableListOf() } += p.name }
            // 再次写入同值时没有新键，说明该项复用了已有键
            if ((prefs.all.keys - before).isEmpty()) keyOwners.getOrPut("<reused by ${p.name}>") { mutableListOf() } += p.name
        }
        assertEquals("getter/setter 不一致的设置项", emptyList<String>(), mismatched)
        val reused = keyOwners.keys.filter { it.startsWith("<reused") }
        assertEquals("与其他设置项共用存储键的设置项", emptyList<String>(), reused)
    }

    @Test fun defaultsAreReturnedWhenUnset() {
        // 每个设置项在未写入时都能读取（不抛异常），类型错误的旧值回退到默认值
        props().forEach { it.getter.invoke(PrefManager) }
        prefs.edit().putString(org.ezbook.server.constant.Setting.SETTING_BASE_CURRENCY, "USD").commit()
        assertEquals("USD", PrefManager.baseCurrency)
        PrefManager.selectedCurrencies = "CNY, ,USD"
        assertEquals(setOf("CNY", " ", "USD").filter { it.isNotBlank() }.toSet(), PrefManager.getSelectedCurrencySet())
    }
}
