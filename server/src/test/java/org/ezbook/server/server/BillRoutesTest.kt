package org.ezbook.server.server

import com.google.gson.JsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class BillRoutesTest : RouteTestBase() {
    private fun at(d: Int, h: Int = 12) = Calendar.getInstance().apply { clear(); set(2026, 9, d, h, 0, 0) }.timeInMillis

    private fun put(json: String) = post("/bill/put", json).ok().get("data").asLong
    private fun bill(id: Long): JsonObject = get("/bill/get?id=$id").ok().getAsJsonObject("data")

    private fun seed(): List<Long> = listOf(
        put("""{"type":"Expend","money":23.456,"time":${at(15)},"shopName":"星巴克","cateName":"餐饮","accountNameFrom":"微信","state":"Wait2Edit"}"""),
        put("""{"type":"Expend","money":10,"time":${at(15, 18)},"shopName":"地铁","cateName":"交通","state":"Edited"}"""),
        put("""{"type":"Income","money":1000,"time":${at(10)},"shopName":"公司","cateName":"工资","state":"Synced"}"""),
        put("""{"type":"Expend","money":5,"time":${at(16)},"shopName":"便利店","state":"Edited","groupId":1}""")
    )

    @Test fun putRoundsMoneyAndUpdatesExisting() {
        val id = seed()[0]
        assertEquals(23.46, bill(id).get("money").asDouble, 0.0)
        val updated = bill(id).apply { addProperty("remark", "和同事") }
        assertEquals(id, put(updated.toString()))
        assertEquals("和同事", bill(id).get("remark").asString)
    }

    @Test fun listGroupedFiltersStatesKeywordsAndChildren() {
        seed()
        val all = get("/bill/list-grouped?year=2026&month=10").ok().getAsJsonArray("data")
        assertEquals(listOf("2026-10-15", "2026-10-10"), all.map { it.asJsonObject.get("date").asString })
        assertEquals(2, all[0].asJsonObject.getAsJsonArray("bills").size()) // 子账单(groupId=1)不显示
        val edited = get("/bill/list-grouped?type=Edited").ok().getAsJsonArray("data")
        assertEquals(1, edited.size())
        val kw = get("/bill/list-grouped?keyword=${enc("星巴克")}").ok().getAsJsonArray("data")
        assertEquals(1, kw.sumOf { it.asJsonObject.getAsJsonArray("bills").size() })
        assertEquals(0, get("/bill/list-grouped?year=2026&month=11").ok().getAsJsonArray("data").size())
    }

    @Test fun groupUngroupRemoveAndClear() {
        val ids = seed()
        assertEquals(listOf(ids[3]), get("/bill/group?id=1").ok().getAsJsonArray("data").map { it.asJsonObject.get("id").asLong })
        post("/bill/unGroup", """{"id":${ids[3]}}""").ok()
        assertEquals(-1L, bill(ids[3]).get("groupId").asLong)
        post("/bill/remove", """{"id":${ids[0]}}""").ok()
        assertTrue(get("/bill/get?id=${ids[0]}").ok().get("data")?.isJsonNull ?: true)
        post("/bill/clear").ok()
        assertEquals(0, get("/bill/range?start=0&end=${Long.MAX_VALUE}").ok().getAsJsonArray("data").size())
    }

    @Test fun syncStatusEditListAndExport() {
        val ids = seed()
        val noSync = get("/bill/sync/list").ok().getAsJsonArray("data").map { it.asJsonObject.get("id").asLong }
        assertTrue(ids[1] in noSync)
        post("/bill/status", """{"id":${ids[1]},"sync":true}""").ok()
        assertEquals("Synced", bill(ids[1]).get("state").asString)
        post("/bill/status", """{"id":${ids[1]},"sync":false}""").ok()
        assertEquals("Edited", bill(ids[1]).get("state").asString)
        assertTrue(get("/bill/edit").ok().getAsJsonArray("data").any { it.asJsonObject.get("id").asLong == ids[0] })
        assertEquals(400, get("/bill/export/list?state=Bad&start=0&end=1").get("code").asInt)
        assertEquals(400, get("/bill/export/list?state=Synced&start=5&end=1").get("code").asInt)
        val exported = get("/bill/export/list?state=Synced&start=0&end=${Long.MAX_VALUE}").ok().getAsJsonArray("data")
        assertEquals(1, exported.size())
    }

    @Test fun monthlyStatsAndSummary() {
        seed()
        assertEquals(400, post("/bill/monthly/stats").get("code").asInt)
        assertEquals(400, post("/bill/monthly/stats?year=2026").get("code").asInt)
        val stats = post("/bill/monthly/stats?year=2026&month=10").ok().getAsJsonObject("data")
        assertEquals(1000.0, stats.get("income").asDouble, 0.01)
        assertTrue(stats.get("expense").asDouble >= 33.46 - 0.01)
        assertEquals(400, get("/bill/summary").get("code").asInt)
        assertEquals(400, get("/bill/summary?start=0").get("code").asInt)
        val summary = get("/bill/summary?start=${at(1)}&end=${at(31)}&period=${enc("本月")}").ok().get("data")
        assertTrue(summary.toString(), summary.toString().contains("星巴克") || summary.toString().contains("餐饮"))
    }

    @Test fun bookBillsPutAndList() {
        post("/bill/book/put?md5=m&type=setting_hash_bill", """[{"money":1.5,"remoteId":"r1","remoteBookId":"b"},{"money":2,"remoteId":"r2","remoteBookId":"b"}]""").ok()
        assertEquals(2, get("/bill/book/list?type=setting_hash_bill").ok().getAsJsonArray("data").size())
        assertEquals("m", post("/setting/get?key=setting_hash_bill").ok().get("data").asString)
        // 再次同步会替换而非累积
        post("/bill/book/put?md5=n&type=setting_hash_bill", """[{"money":3,"remoteId":"r3"}]""").ok()
        assertEquals(listOf("r3"), get("/bill/book/list?type=setting_hash_bill").ok().getAsJsonArray("data").map { it.asJsonObject.get("remoteId").asString })
    }

    @Test fun parseStates() {
        assertEquals(listOf("A", "B"), parseBillListStates(" A, ,B ", listOf("X")))
        assertEquals(listOf("X"), parseBillListStates(" , ", listOf("X")))
        assertEquals(listOf("X"), parseBillListStates(null, listOf("X")))
    }
}
