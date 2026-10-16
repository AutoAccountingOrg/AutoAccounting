package org.ezbook.server.tools

import org.ezbook.server.constant.BillState
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** 合并到用户已编辑/已同步的父账单时不得覆盖用户字段 */
class BillMergerLockTest {
    private val child = BillInfoModel(
        accountNameFrom = "工商银行(1234)", shopName = "财付通", shopItem = "星巴克",
        cateName = "餐饮", remark = "短信", channel = "工商银行[支出]", ruleName = "短信工行"
    )

    @Test fun lockedStates() {
        assertFalse(BillMerger.isUserLocked(BillInfoModel(state = BillState.Wait2Edit)))
        assertTrue(BillMerger.isUserLocked(BillInfoModel(state = BillState.Edited)))
        assertTrue(BillMerger.isUserLocked(BillInfoModel(state = BillState.Synced)))
    }

    @Test fun editedParentKeepsUserFieldsAndOnlyFillsEmpty() {
        val parent = BillInfoModel(
            state = BillState.Edited, accountNameFrom = "我的微信", shopName = "", shopItem = "",
            cateName = "咖啡", remark = "和同事", channel = "微信[通知]", ruleName = "微信"
        )
        BillMerger.mergeBillData(child, parent, emptyList())
        assertEquals("我的微信", parent.accountNameFrom)
        assertEquals("咖啡", parent.cateName)
        assertEquals("和同事", parent.remark)
        assertEquals("财付通", parent.shopName)          // 空字段被补全
        assertEquals("星巴克", parent.shopItem)
        assertEquals("微信[通知] 工商银行[支出]", parent.channel) // 元数据照常合并
    }

    @Test fun editedParentWithOtherCategoryGetsChildCategory() {
        val parent = BillInfoModel(state = BillState.Synced, cateName = "其他")
        BillMerger.mergeBillData(child, parent, emptyList())
        assertEquals("餐饮", parent.cateName)
    }

    @Test fun pendingParentStillMergesNormally() {
        val parent = BillInfoModel(state = BillState.Wait2Edit, accountNameFrom = "微信", shopName = "美团")
        BillMerger.mergeBillData(child, parent, emptyList())
        assertEquals("工商银行(1234)", parent.accountNameFrom) // 未锁定：具体卡号优先于通用钱包
        assertEquals("美团 财付通", parent.shopName)
    }
}
