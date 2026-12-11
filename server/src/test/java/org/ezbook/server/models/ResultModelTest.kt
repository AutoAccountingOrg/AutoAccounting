package org.ezbook.server.models

import com.google.gson.Gson
import org.junit.Assert.*
import org.junit.Test

/** ResultModel 的序列化与 API 测试。 */
class ResultModelTest {

    private val gson = Gson()

    @Test fun okReturnsCorrectCodeAndMessage() {
        val r = ResultModel.ok<String>("hello")
        assertEquals(200, r.code)
        assertEquals("OK", r.msg)
        assertEquals("hello", r.data)
    }

    @Test fun okWithData() {
        val r = ResultModel.ok(mapOf("a" to 1))
        assertEquals(200, r.code)
        assertNotNull(r.data)
    }

    @Test fun okWithoutData() {
        val r = ResultModel.ok<Unit>()
        assertEquals(200, r.code)
        assertNull(r.data)
    }

    @Test fun errorReturnsNullData() {
        val r = ResultModel.error(404, "not found")
        assertEquals(404, r.code)
        assertEquals("not found", r.msg)
        assertNull(r.data)
    }

    @Test fun serializationRoundTrip() {
        val r = ResultModel.ok(listOf(1, 2, 3))
        val json = gson.toJson(r)
        val parsed = gson.fromJson(json, ResultModel::class.java)
        assertEquals(r.code, parsed.code)
        assertEquals(r.msg, parsed.msg)
    }

    @Test fun genericDataPreservesType() {
        val data = listOf("a", "b")
        val r = ResultModel.ok(data)
        val json = gson.toJson(r)
        val type = object : com.google.gson.reflect.TypeToken<ResultModel<List<String>>>() {}.type
        val parsed = gson.fromJson<ResultModel<List<String>>>(json, type)
        assertEquals(data, parsed.data)
    }
}
