package net.ankio.auto.http.api

import kotlinx.coroutines.runBlocking
import org.ezbook.server.constant.BillType
import org.ezbook.server.constant.DataType
import org.ezbook.server.constant.LogLevel
import org.ezbook.server.db.model.AppDataModel
import org.ezbook.server.db.model.AssetsMapModel
import org.ezbook.server.db.model.AssetsModel
import org.ezbook.server.db.model.BookBillModel
import org.ezbook.server.db.model.CategoryMapModel
import org.ezbook.server.db.model.CategoryModel
import org.ezbook.server.db.model.CategoryRuleModel
import org.ezbook.server.db.model.RuleModel
import org.ezbook.server.db.model.TagModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogApiIntegrationTest : LocalServerTestBase() {
    @Test fun settings() = runBlocking<Unit> {
        SettingAPI.set("k", "v 1&2")
        assertEquals("v 1&2", SettingAPI.get("k", "d"))
        assertEquals("d", SettingAPI.get("missing", "d"))
        assertTrue(SettingAPI.list().any { it.key == "k" })
        assertNotNull(HomeAPI.index())
    }

    @Test fun assetsAndMaps() = runBlocking<Unit> {
        AssetsAPI.put(arrayListOf(AssetsModel().apply { name = "微信" }, AssetsModel().apply { name = "A&B 银行" }), "m")
        assertEquals(2, AssetsAPI.list().size)
        val ab = AssetsAPI.getByName("A&B 银行")
        assertEquals("A&B 银行", ab?.name)
        val id = AssetsAPI.save(AssetsModel().apply { name = "现金" })
        assertEquals("现金", AssetsAPI.getById(id)!!.name)
        AssetsAPI.delete(id)
        assertNull(AssetsAPI.getById(id))

        val mapId = AssetsMapAPI.put(AssetsMapModel().apply { name = "工商银行#1234"; mapName = "" })
        assertEquals(1, AssetsMapAPI.empty().size)
        assertEquals("工商银行#1234", AssetsMapAPI.getByName("工商银行#1234")?.name)
        assertEquals(1, AssetsMapAPI.list(1, 10).size)
        assertTrue(AssetsMapAPI.reapply())
        AssetsMapAPI.remove(mapId)
        assertTrue(AssetsMapAPI.list(1, 10).isEmpty())
    }

    @Test fun categoriesAndRules() = runBlocking<Unit> {
        CategoryAPI.put(listOf(CategoryModel().apply { name = "餐饮"; remoteBookId = "b"; remoteParentId = "-1"; type = BillType.Expend }), "m")
        val cat = CategoryAPI.list("b", BillType.Expend, "-1").single()
        assertEquals("餐饮", CategoryAPI.getByName("餐饮", "b", BillType.Expend.name)?.name)
        assertEquals("餐饮", CategoryAPI.getById(cat.id)!!.name)
        val id = CategoryAPI.save(CategoryModel().apply { name = "交通"; remoteBookId = "b"; remoteParentId = "-1"; type = BillType.Expend })
        CategoryAPI.delete(id)
        assertEquals(1, CategoryAPI.list("b", BillType.Expend, "-1").size)

        CategoryMapAPI.put(CategoryMapModel().apply { name = "美食+饮品"; mapName = "餐饮" })
        assertEquals(1, CategoryMapAPI.list(1, 10).size)
        CategoryMapAPI.remove(CategoryMapAPI.list(1, 10).single().id)
        assertTrue(CategoryMapAPI.list(1, 10).isEmpty())

        val ruleId = CategoryRuleAPI.put(CategoryRuleModel().apply { js = "x"; element = "[]" })
        assertEquals(1, CategoryRuleAPI.list().size)
        CategoryRuleAPI.remove(ruleId)
        assertTrue(CategoryRuleAPI.list().isEmpty())

        RuleManageAPI.add(RuleModel().apply { app = "com.tencent.mm"; type = "NOTICE"; name = "微信支付"; creator = "system" })
        RuleManageAPI.put(RuleModel().apply { app = "com.android.phone"; type = "DATA"; name = "短信"; creator = "user" })
        assertEquals(2, RuleManageAPI.list("", "", "", 1, 10).size)
        assertEquals("微信支付", RuleManageAPI.system("微信支付")?.name)
        val user = RuleManageAPI.list("", "", "user", 1, 10).single()
        RuleManageAPI.update(user.apply { enabled = false })
        assertFalse(RuleManageAPI.list("", "", "user", 1, 10).single().enabled)
        RuleManageAPI.delete(user.id)
        assertTrue(RuleManageAPI.apps().toString().contains("com.tencent.mm"))
        RuleManageAPI.deleteSystemRule()
    }

    @Test fun dataLogsBookBillsAndTasks() = runBlocking<Unit> {
        AppDataAPI.put(AppDataModel().apply { data = "已支付 1&2"; app = "com.tencent.mm"; type = DataType.NOTICE; time = 1 })
        val list = AppDataAPI.list("com.tencent.mm", "", null, 1, 10, "1&2")
        assertEquals(1, list.size)
        assertTrue(AppDataAPI.apps().toString().contains("com.tencent.mm"))
        AppDataAPI.delete(list.single().id)
        AppDataAPI.clear()

        LogAPI.add(LogLevel.ERROR, "app", "loc", "boom")
        // 缓冲中的日志在延迟发送前不可见，flush 后立即可见
        LogAPI.flush()
        assertEquals(listOf("app"), LogAPI.getApps())
        assertEquals("boom", LogAPI.list(levelFilter = listOf("ERROR")).single().message)
        LogAPI.clear()
        assertTrue(LogAPI.list().isEmpty())

        BookBillAPI.put(arrayListOf(BookBillModel().apply { money = 2.0; remoteId = "r" }), "m", "setting_hash_bill")
        assertEquals(1, BookBillAPI.list("setting_hash_bill").size)

        val taskId = AnalysisTaskAPI.createTask("本月", 1, 2)!!
        assertNull(AnalysisTaskAPI.createTask("本月", 1, 2))
        assertEquals("本月", AnalysisTaskAPI.getTaskById(taskId)!!.title)
        assertEquals(1, AnalysisTaskAPI.getAllTasks().size)
        assertEquals(1, AnalysisTaskAPI.getTasksPage(1, 5).size)
        assertTrue(AnalysisTaskAPI.deleteTask(taskId))
        assertTrue(AnalysisTaskAPI.clearAllTasks())

        assertTrue(AiAPI.getProviders().isNotEmpty())
        assertTrue(TagAPI.checkNameAvailable("C#"))
        TagAPI.put(TagModel().apply { name = "C#" })
        assertFalse(TagAPI.checkNameAvailable("C#"))
    }

    @Test fun bufferedLogIsSentAutomaticallyAfterInterval() = runBlocking<Unit> {
        LogAPI.flush()
        LogAPI.add(LogLevel.INFO, "idle", "loc", "last words")
        var seen = false
        val deadline = System.currentTimeMillis() + 8_000
        while (!seen && System.currentTimeMillis() < deadline) {
            kotlinx.coroutines.delay(200)
            seen = LogAPI.getApps().contains("idle")
        }
        assertTrue("空闲前最后一条日志应在间隔后自动发送", seen)
    }
}
