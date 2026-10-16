package org.ezbook.server.tools

import com.google.gson.JsonParser
import kotlinx.coroutines.runBlocking
import org.ezbook.server.constant.BillState
import org.ezbook.server.constant.BillType
import org.ezbook.server.constant.Setting
import org.ezbook.server.db.model.AssetsMapModel
import org.ezbook.server.db.model.AssetsModel
import org.ezbook.server.db.model.BillInfoModel
import org.ezbook.server.db.model.SettingModel
import org.ezbook.server.server.RouteTestBase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class AssetsTransferSummaryTest : RouteTestBase() {
    private fun set(key: String, v: String) = runBlocking {
        db.settingDao().insert(SettingModel().apply { this.key = key; value = v })
    }

    @Before fun seed() = runBlocking {
        set(Setting.SETTING_ASSET_MANAGER, "true")
        set(Setting.AUTO_ASSET_MAPPING, "true")
        set(Setting.FEATURE_AI_AVAILABLE, "false")
        listOf("微信零钱", "招商银行储蓄卡(1234)", "工商银行信用卡(5678)").forEach { n ->
            db.assetsDao().insert(AssetsModel().apply { name = n })
        }
        db.assetsMapDao().insert(AssetsMapModel().apply { name = "零钱"; mapName = "微信零钱" })
        db.assetsMapDao().insert(AssetsMapModel().apply { name = "^花呗.*"; mapName = "支付宝花呗"; regex = true })
        Unit
    }

    private fun map(from: String, to: String = "", type: BillType = BillType.Expend) = runBlocking {
        BillInfoModel(type = type, accountNameFrom = from, accountNameTo = to).also { AssetsMap().setAssetsMap(it, useAi = false) }
    }

    @Test fun mappingOrder() {
        assertEquals("微信零钱", map("微信零钱").accountNameFrom)              // 资产直接命中
        assertEquals("微信零钱", map("零钱").accountNameFrom)                  // 自定义映射
        assertEquals("支付宝花呗", map("花呗(分期)").accountNameFrom)           // 正则映射
        assertEquals("招商银行储蓄卡(1234)", map("招商银行(1234)").accountNameFrom) // 卡号
        assertEquals("微信支付", map("微信支付").accountNameFrom)              // 过于宽泛，不自动匹配
    }

    @Test fun unknownAccountCreatesEmptyPlaceholderAndCardNumberRules() = runBlocking {
        assertEquals("建设银行(9999)", map("建设银行(9999)").accountNameFrom)
        assertTrue(db.assetsMapDao().empty().any { it.name == "建设银行(9999)" })
        val assets = db.assetsDao().load()
        assertNull(AssetsMap().findByCardNumber(assets, "工商银行(1234)"))     // 银行不一致
        assertNull(AssetsMap().findByCardNumber(assets, "建行2"))             // 位数不足
        assertEquals("工商银行信用卡(5678)", AssetsMap().findByCardNumber(assets, "尾号5678"))
    }

    @Test fun lendingTypesSkipOneSideAndDisabledFeatureSkipsAll() {
        val lend = map("零钱", "零钱", BillType.ExpendLending)
        assertEquals("微信零钱", lend.accountNameFrom)
        assertEquals("零钱", lend.accountNameTo)
        set(Setting.SETTING_ASSET_MANAGER, "false")
        assertEquals("零钱", map("零钱").accountNameFrom)
    }

    @Test fun transferPairingAndMerge() = runBlocking {
        set(Setting.AUTO_TRANSFER_RECOGNITION, "true")
        set(Setting.AUTO_TRANSFER_TIME_THRESHOLD, "120")
        val out = BillInfoModel(type = BillType.Expend, money = 500.0, time = 100_000, accountNameFrom = "招商银行储蓄卡(1234)", cateName = "其他", state = BillState.Wait2Edit)
        out.id = db.billInfoDao().insert(out)
        val income = BillInfoModel(type = BillType.Income, money = 500.0, time = 160_000, accountNameFrom = "微信零钱", cateName = "其他")
        income.id = db.billInfoDao().insert(income)
        val partner = TransferRecognizer.recognize(income)!!
        assertEquals(out.id, partner.id)
        TransferRecognizer.process(income, partner)
        val parent = db.billInfoDao().queryId(out.id)!!
        assertEquals(BillType.Transfer, parent.type)
        assertEquals("招商银行储蓄卡(1234)", parent.accountNameFrom)
        assertEquals("微信零钱", parent.accountNameTo)
        assertEquals(out.id, db.billInfoDao().queryId(income.id)!!.groupId)
        // 时间窗口外不配对
        assertNull(TransferRecognizer.recognize(BillInfoModel(type = BillType.Income, money = 500.0, time = 900_000)))
    }

    @Test fun syncedBillIsNotConvertedToTransfer() = runBlocking {
        set(Setting.AUTO_TRANSFER_RECOGNITION, "true")
        val synced = BillInfoModel(type = BillType.Expend, money = 88.0, time = 100_000, state = BillState.Synced)
        synced.id = db.billInfoDao().insert(synced)
        assertNull(TransferRecognizer.recognize(BillInfoModel(type = BillType.Income, money = 88.0, time = 100_500)))
    }

    @Test fun summaryJsonComparesWithPreviousPeriod() = runBlocking {
        val day = 86_400_000L
        db.billInfoDao().insert(BillInfoModel(type = BillType.Income, money = 1000.0, time = 10 * day, cateName = "工资", state = BillState.Edited))
        db.billInfoDao().insert(BillInfoModel(type = BillType.Expend, money = 250.0, time = 11 * day, cateName = "餐饮", shopName = "星巴克", state = BillState.Edited))
        db.billInfoDao().insert(BillInfoModel(type = BillType.Expend, money = 100.0, time = 3 * day, cateName = "交通", state = BillState.Edited))
        val period = SummaryService.getPeriodData(7 * day, 14 * day)
        assertEquals(1000.0, period.income, 0.01)
        assertEquals(250.0, period.expense, 0.01)
        assertEquals(75.0, period.savingsRate, 0.01)
        val json = JsonParser.parseString(SummaryService.generateSummary(7 * day, 14 * day, "本周")).toString()
        assertTrue(json, json.contains("本周") && json.contains("餐饮") && json.contains("星巴克"))
        assertTrue(json, json.contains("交通") || json.contains("100"))
        val empty = SummaryService.getPeriodData(100 * day, 101 * day)
        assertEquals(0.0, empty.savingsRate, 0.0)
    }

    @Test fun memoryCacheExpiryAndPop() {
        val c = MemoryCache()
        c.put("a", 1, durationSeconds = 60)
        assertEquals(1, c.get("a"))
        assertEquals(1, c.pop("a"))
        assertNull(c.get("a"))
        c.put("b", 2, durationSeconds = 0)
        Thread.sleep(5)
        assertNull(c.get("b"))
        c.put("c", 3); c.remove("c"); assertNull(c.get("c"))
        c.put("d", 4); c.clear(); assertNull(c.get("d"))
    }
}
