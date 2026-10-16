package net.ankio.auto.ui.dialog

import org.ezbook.server.constant.BillAction
import org.ezbook.server.constant.Setting
import org.junit.Assert.assertEquals
import org.junit.Test

/** 清空/轮询必须使用 Hook 端上传时的同一同步类型 */
class BillSelectorHashTest {
    @Test fun hashKeyMatchesHookUploadType() {
        assertEquals(Setting.HASH_BILL, selectorHashKey(BillAction.SYNC_RECENT_EXPENSE_BILL))
        assertEquals(Setting.HASH_BAOXIAO_BILL, selectorHashKey(BillAction.SYNC_REIMBURSE_BILL))
    }
}
