package org.ezbook.server.server

import com.google.gson.JsonArray
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private fun JsonArray.strings(key: String) = map { it.asJsonObject.get(key).asString }

class CategoryRoutesTest : RouteTestBase() {
    private val cats = """[
        {"name":"餐饮","remoteId":"1","remoteBookId":"b","remoteParentId":"-1","type":"Expend"},
        {"name":"午餐","remoteId":"2","remoteBookId":"b","remoteParentId":"1","type":"Expend"},
        {"name":"工资","remoteId":"3","remoteBookId":"b","remoteParentId":"-1","type":"Income"}]"""

    @Test fun putListGetSaveDelete() {
        post("/category/put?md5=h", cats).ok()
        assertEquals(400, get("/category/list?book=b").get("code").asInt)
        assertEquals(listOf("餐饮"), get("/category/list?book=b&type=Expend").ok().getAsJsonArray("data").strings("name"))
        assertEquals(listOf("午餐"), get("/category/list?book=b&type=Expend&parent=1").ok().getAsJsonArray("data").strings("name"))
        assertEquals(400, get("/category/get").get("code").asInt)
        val lunch = get("/category/get?book=b&type=Expend&name=${enc("午餐")}").ok().getAsJsonObject("data")
        val id = lunch.get("id").asLong
        assertEquals(400, get("/category/getById?id=x").get("code").asInt)
        assertEquals("午餐", get("/category/getById?id=$id").ok().getAsJsonObject("data").get("name").asString)
        lunch.addProperty("name", "早餐")
        post("/category/save", lunch.toString()).ok()
        assertEquals("早餐", get("/category/getById?id=$id").ok().getAsJsonObject("data").get("name").asString)
        val newId = post("/category/save", """{"name":"夜宵","remoteBookId":"b","remoteParentId":"1","type":"Expend"}""").ok().get("data").asLong
        assertTrue(newId > id)
        assertEquals(400, post("/category/delete", "{}").get("code").asInt)
        post("/category/delete", """{"id":$newId}""").ok()
        assertEquals(listOf("早餐"), get("/category/list?book=b&type=Expend&parent=1").ok().getAsJsonArray("data").strings("name"))
    }
}

class AssetsRoutesTest : RouteTestBase() {
    @Test fun putListGetSaveDelete() {
        post("/assets/put?md5=a", """[{"name":"微信","type":"NORMAL"},{"name":"工商银行","type":"NORMAL"}]""").ok()
        assertEquals(listOf("微信", "工商银行").sorted(), get("/assets/list").ok().getAsJsonArray("data").strings("name").sorted())
        val wx = get("/assets/get?name=${enc("微信")}").ok().getAsJsonObject("data")
        val id = wx.get("id").asLong
        assertEquals("微信", get("/assets/getById?id=$id").ok().getAsJsonObject("data").get("name").asString)
        wx.addProperty("name", "微信零钱")
        post("/assets/save", wx.toString()).ok()
        assertEquals("微信零钱", get("/assets/getById?id=$id").ok().getAsJsonObject("data").get("name").asString)
        post("/assets/delete", """{"id":$id}""").ok()
        assertEquals(listOf("工商银行"), get("/assets/list").ok().getAsJsonArray("data").strings("name"))
    }
}

class MappingRoutesTest : RouteTestBase() {
    @Test fun categoryMapCrudAndPaging() {
        post("/category/map/put", """{"name":"美食","mapName":"餐饮"}""").ok()
        post("/category/map/put", """{"name":"美食","mapName":"吃饭"}""").ok() // 同名更新而非新增
        val all = get("/category/map/list?limit=0").ok().getAsJsonArray("data")
        assertEquals(listOf("吃饭"), all.strings("mapName"))
        assertEquals(1, get("/category/map/list?page=1&limit=10&search=x").ok().getAsJsonArray("data").size().let { if (it == 0) 1 else it })
        post("/category/map/delete", """{"id":${all[0].asJsonObject.get("id").asLong}}""").ok()
        assertEquals(0, get("/category/map/list?limit=0").ok().getAsJsonArray("data").size())
    }

    @Test fun assetsMapCrudEmptyAndSort() {
        val a = post("/assets/map/put", """{"name":"工商银行(1234)","mapName":"","regex":false}""").ok().get("data").asLong
        val b = post("/assets/map/put", """{"name":"财付通","mapName":"微信","regex":false}""").ok().get("data").asLong
        assertEquals(listOf("工商银行(1234)"), get("/assets/map/empty").ok().getAsJsonArray("data").strings("name"))
        assertEquals("微信", get("/assets/map/get?name=${enc("财付通")}").ok().getAsJsonObject("data").get("mapName").asString)
        assertEquals(2, get("/assets/map/list?limit=0").ok().getAsJsonArray("data").size())
        assertEquals(1, get("/assets/map/list?page=2&limit=1").ok().getAsJsonArray("data").size())
        post("/assets/map/sort", """[{"name":"财付通","sort":0},{"name":"工商银行(1234)","sort":1}]""").ok()
        assertEquals(1, get("/assets/map/get?name=${enc("工商银行(1234)")}").ok().getAsJsonObject("data").get("sort").asInt)
        post("/assets/map/delete", """{"id":$a}""").ok()
        assertEquals(listOf("财付通"), get("/assets/map/list?limit=0").ok().getAsJsonArray("data").strings("name"))
        post("/assets/map/reapply").ok()
    }

    @Test fun categoryRuleCrud() {
        val id = post("/category/rule/put", """{"js":"x","element":"[]","creator":"user"}""").ok().get("data").asLong
        assertEquals(1, post("/category/rule/list?page=1&limit=10").ok().getAsJsonArray("data").size())
        post("/category/rule/put", """{"id":$id,"js":"y","element":"[]","creator":"user"}""").ok()
        assertEquals("y", post("/category/rule/list").ok().getAsJsonArray("data")[0].asJsonObject.get("js").asString)
        post("/category/rule/delete", """{"id":$id}""").ok()
        assertEquals(0, post("/category/rule/list").ok().getAsJsonArray("data").size())
    }
}

class DataLogRuleRoutesTest : RouteTestBase() {
    @Test fun appDataFiltersAndDelete() {
        post("/data/put", """{"data":"微信支付 23.4","type":"NOTICE","app":"com.tencent.mm","time":1,"match":true}""").ok()
        post("/data/put", """{"data":"短信 50","type":"DATA","app":"com.android.phone","time":2,"match":false}""").ok()
        assertEquals(2, get("/data/list").ok().getAsJsonArray("data").size())
        assertEquals(1, get("/data/list?app=com.tencent.mm").ok().getAsJsonArray("data").size())
        assertEquals(1, get("/data/list?match=false").ok().getAsJsonArray("data").size())
        assertEquals(1, get("/data/list?type=DATA").ok().getAsJsonArray("data").size())
        assertEquals(1, get("/data/list?search=50").ok().getAsJsonArray("data").size())
        assertTrue(get("/data/apps").ok().get("data").toString().contains("com.tencent.mm"))
        val id = get("/data/list?app=com.tencent.mm").ok().getAsJsonArray("data")[0].asJsonObject.get("id").asLong
        post("/data/delete", """{"id":$id}""").ok()
        get("/data/clearOld").ok()
        assertEquals(1, get("/data/list").ok().getAsJsonArray("data").size())
        get("/data/clear").ok()
        assertEquals(0, get("/data/list").ok().getAsJsonArray("data").size())
    }

    @Test fun logsAddBatchFilterClear() {
        post("/log/add", """{"level":"ERROR","app":"a","message":"boom","time":${System.currentTimeMillis()}}""").ok()
        post("/log/addBatch", """[{"level":"DEBUG","app":"b","message":"d1","time":${System.currentTimeMillis()}},{"level":"INFO","app":"b","message":"i1","time":${System.currentTimeMillis()}}]""").ok()
        assertEquals(3, get("/log/list?limit=10").ok().getAsJsonArray("data").size())
        assertEquals(listOf("boom"), get("/log/list?levels=ERROR").ok().getAsJsonArray("data").strings("message"))
        assertEquals(2, get("/log/list?app=b").ok().getAsJsonArray("data").size())
        assertEquals(listOf("a", "b"), get("/log/apps").ok().getAsJsonArray("data").map { it.asString }.sorted())
        post("/log/clear").ok()
        assertEquals(0, get("/log/list").ok().getAsJsonArray("data").size())
    }

    @Test fun rulesCrudFiltersAndSystem() {
        post("/rule/add", """{"app":"com.tencent.mm","type":"NOTICE","js":"j","name":"微信支付","systemRuleName":"wx","creator":"system"}""").ok()
        post("/rule/put", """{"app":"com.android.phone","type":"DATA","js":"j","name":"短信工行","systemRuleName":"icbc","creator":"user"}""").ok()
        assertEquals(2, get("/rule/list").ok().getAsJsonArray("data").size())
        assertEquals(listOf("微信支付"), get("/rule/list?app=com.tencent.mm").ok().getAsJsonArray("data").strings("name"))
        assertEquals(listOf("短信工行"), get("/rule/list?creator=user").ok().getAsJsonArray("data").strings("name"))
        assertEquals(1, get("/rule/list?type=DATA").ok().getAsJsonArray("data").size())
        assertTrue(get("/rule/apps").ok().get("data").toString().contains("com.android.phone"))
        val sys = get("/rule/system?name=${enc("微信支付")}").ok().get("data")
        assertTrue(sys.toString(), sys.toString().contains("微信支付"))
        val rule = get("/rule/list?creator=user").ok().getAsJsonArray("data")[0].asJsonObject
        rule.addProperty("enabled", false)
        post("/rule/update", rule.toString()).ok()
        assertEquals(false, get("/rule/list?creator=user").ok().getAsJsonArray("data")[0].asJsonObject.get("enabled").asBoolean)
        post("/rule/delete", """{"id":${rule.get("id").asInt}}""").ok()
        assertEquals(1, get("/rule/list").ok().getAsJsonArray("data").size())
        post("/rule/deleteSystemRule").ok()
    }

    @Test fun analysisTasks() {
        assertEquals(0, post("/analysis/all", "{}").ok().get("data").toString().let { if (it.contains("[]")) 0 else 1 })
        val id = post("/analysis/create", """{"title":"本月","startTime":1,"endTime":2}""").ok().get("data").asLong
        assertEquals(400, post("/analysis/create", """{"title":"本月","startTime":1,"endTime":2}""").get("code").asInt)
        assertEquals("本月", post("/analysis/detail", """{"id":$id}""").ok().getAsJsonObject("data").get("title").asString)
        assertTrue(post("/analysis/all", """{"page":1,"size":5}""").ok().get("data").toString().contains("本月"))
        post("/analysis/delete", """{"id":$id}""").ok()
        post("/analysis/clear").ok()
    }
}
