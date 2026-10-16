package net.ankio.auto.http.api

import kotlinx.coroutines.runBlocking
import org.ezbook.server.constant.BillState
import org.ezbook.server.constant.BillType
import org.ezbook.server.db.model.BillInfoModel
import org.ezbook.server.db.model.BookNameModel
import org.ezbook.server.db.model.TagModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BillApiIntegrationTest : LocalServerTestBase() {
    @Test fun billLifecycle() = runBlocking<Unit> {
        val now = System.currentTimeMillis()
        BillAPI.put(BillInfoModel(type = BillType.Expend, money = 12.345, time = now, shopName = "星巴克", state = BillState.Edited))
        val id = db.billInfoDao().getBillsByTimeRange(0, Long.MAX_VALUE).single().id
        val bill = BillAPI.get(id)!!
        assertEquals(12.35, bill.money, 0.0)
        assertTrue(BillAPI.sync().any { it.id == id })
        BillAPI.status(id, true)
        assertEquals(BillState.Synced, BillAPI.get(id)!!.state)
        assertFalse(BillAPI.sync().any { it.id == id })
        BillAPI.put(BillInfoModel(type = BillType.Expend, money = 1.0, time = now, groupId = id, state = BillState.Edited))
        val child = BillAPI.getBillByGroup(id).single()
        BillAPI.unGroup(child.id)
        assertEquals(-1L, BillAPI.get(child.id)!!.groupId)
        val cal = java.util.Calendar.getInstance()
        val stats = BillAPI.getMonthlyStats(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)!!
        assertTrue(stats["expense"]!! >= 13.0)
        assertTrue(BillAPI.summary(now - 86_400_000, now + 86_400_000, "今天")!!.isNotEmpty())
        BillAPI.remove(id)
        assertNull(BillAPI.get(id))
        BillAPI.put(BillInfoModel(money = 3.0, time = now, state = BillState.Wait2Edit))
        assertEquals(1, BillAPI.edit().size)
        BillAPI.clear()
        assertTrue(BillAPI.edit().isEmpty())
    }

    @Test fun booksAndTags() = runBlocking<Unit> {
        assertEquals("默认账本", BookNameAPI.list().single().name)
        BookNameAPI.add(BookNameModel().apply { name = "旅行"; remoteId = "t" })
        assertEquals("旅行", BookNameAPI.getBook("旅行").name)
        val travel = BookNameAPI.list().first { it.name == "旅行" }
        BookNameAPI.update(travel.apply { name = "出差" })
        assertTrue(BookNameAPI.list().any { it.name == "出差" })
        BookNameAPI.delete(travel.id)
        BookNameAPI.put(arrayListOf(BookNameModel().apply { name = "A" }), "md5")
        assertEquals("A", BookNameAPI.getDefaultBook().name)

        TagAPI.put(TagModel().apply { name = "报销"; group = "工作" })
        assertEquals(1, TagAPI.count())
        assertFalse(TagAPI.checkNameAvailable("报销"))
        val tag = TagAPI.all().single()
        assertEquals("报销", TagAPI.getById(tag.id)!!.name)
        assertEquals(listOf("工作"), TagAPI.getGroups())
        TagAPI.batchInsert(listOf(TagModel().apply { name = "x" }, TagModel().apply { name = "y" }))
        assertEquals(2, TagAPI.list(1, 10).size)
        TagAPI.remove(TagAPI.all().first().id)
        assertEquals(1, TagAPI.count())
    }
}
