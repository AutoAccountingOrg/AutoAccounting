package org.ezbook.server.server

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingRoutesTest : RouteTestBase() {
    @Test fun baseReturnsVersion() {
        assertEquals(200, get("/").get("code").asInt)
    }

    @Test fun setThenGetAndList() {
        post("/setting/set?key=setting_auto_group", "false").ok()
        assertEquals("false", post("/setting/get?key=setting_auto_group").ok().get("data").asString)
        // 未设置的键不返回 data（客户端回退到默认值），显式保存的空串原样返回
        assertEquals(true, post("/setting/get?key=missing").ok().get("data")?.isJsonNull ?: true)
        post("/setting/set?key=empty", "").ok()
        assertEquals("", post("/setting/get?key=empty").ok().get("data").asString)
        val list = post("/setting/list").ok().getAsJsonArray("data")
        assertEquals(true, list.any { it.asJsonObject.get("key").asString == "setting_auto_group" })
    }
}
