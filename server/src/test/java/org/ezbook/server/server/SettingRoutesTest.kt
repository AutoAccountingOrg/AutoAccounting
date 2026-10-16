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
        assertEquals("", post("/setting/get?key=missing").ok().get("data").asString)
        val list = post("/setting/list").ok().getAsJsonArray("data")
        assertEquals(true, list.any { it.asJsonObject.get("key").asString == "setting_auto_group" })
    }
}
