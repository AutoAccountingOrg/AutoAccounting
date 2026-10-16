package org.ezbook.server.server

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BookRoutesTest : RouteTestBase() {
    private fun names() = post("/book/list").ok().getAsJsonArray("data").map { it.asJsonObject.get("name").asString }

    @Test fun listCreatesDefaultBookWhenEmpty() {
        assertEquals(listOf("默认账本"), names())
    }

    @Test fun addUpdateDeleteAndResolve() {
        val id = post("/book/add", """{"name":"旅行","icon":"","remoteId":"travel","id":99}""").ok().get("data").asLong
        assertTrue(id > 0)
        assertEquals(listOf("旅行"), names())
        post("/book/update", """{"id":$id,"name":"出差","icon":"x","remoteId":"travel"}""").ok()
        assertEquals("出差", get("/book/get?name=${enc("出差")}").ok().getAsJsonObject("data").get("name").asString)
        // 不存在的名称回退到第一个账本
        assertEquals("出差", get("/book/get?name=nope").ok().getAsJsonObject("data").get("name").asString)
        assertEquals("出差", get("/book/default").ok().getAsJsonObject("data").get("name").asString)
        post("/book/delete", """{"id":$id}""").ok()
        assertEquals(listOf("默认账本"), names())
    }

    @Test fun putReplacesAllAndStoresHash() {
        post("/book/put?md5=abc", """[{"name":"A","remoteId":"a"},{"name":"B","remoteId":"b"}]""").ok()
        assertEquals(listOf("A", "B"), names().sorted())
        assertEquals("abc", post("/setting/get?key=${org.ezbook.server.constant.Setting.HASH_BOOK}").ok().get("data").asString)
        post("/book/put?md5=def", """[{"name":"C","remoteId":"c"}]""").ok()
        assertEquals(listOf("C"), names())
    }
}

class TagRoutesTest : RouteTestBase() {
    @Test fun crudAndNameUniqueness() {
        val id = post("/tag/put", """{"name":"出差","color":"#fff","group":"g"}""").ok().get("data").asLong
        assertEquals(400, post("/tag/put", """{"name":"出差"}""").get("code").asInt)
        assertFalse(get("/tag/check?name=${enc("出差")}").ok().get("data").asBoolean)
        assertTrue(get("/tag/check?name=${enc("出差")}&id=$id").ok().get("data").asBoolean)
        post("/tag/put", """{"id":$id,"name":"报销"}""").ok()
        assertEquals("报销", get("/tag/get?id=$id").ok().getAsJsonObject("data").get("name").asString)
        assertEquals(1, get("/tag/count").ok().get("data").asInt)
        post("/tag/delete", """{"id":$id}""").ok()
        assertEquals(0, get("/tag/count").ok().get("data").asInt)
    }

    @Test fun batchPagingAndSearch() {
        assertEquals(400, post("/tag/batch", "[]").get("code").asInt)
        assertEquals(400, post("/tag/batch", "not json").get("code").asInt)
        val body = (1..15).joinToString(",", "[", "]") { """{"id":$it,"name":"标签$it"}""" }
        post("/tag/batch?md5=x", body).ok()
        assertEquals(15, get("/tag/list?limit=0").ok().getAsJsonArray("data").size())
        assertEquals(10, get("/tag/list?page=1&limit=10").ok().getAsJsonArray("data").size())
        assertEquals(5, get("/tag/list?page=2&limit=10").ok().getAsJsonArray("data").size())
        assertEquals(7, get("/tag/list?search=1&limit=20").ok().getAsJsonArray("data").size())
        // 标签1、标签10..15（Robolectric 的 SQLite 对中文 LIKE 不匹配，设备上已验证中文搜索正常）
    }
}
