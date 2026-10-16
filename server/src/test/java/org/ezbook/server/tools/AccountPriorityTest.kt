package org.ezbook.server.tools

import org.ezbook.server.db.model.AssetsModel
import org.junit.Assert.assertEquals
import org.junit.Test

/** 合并父账单的账户选择：按支付工具优先级而非名称长度 */
class AccountPriorityTest {
    private fun pick(src: String, tgt: String, known: List<String> = emptyList()) =
        BillMerger.selectBetterAccount(src, tgt, known.map { n -> AssetsModel().apply { name = n } })

    @Test fun ranks() {
        assertEquals(3, BillMerger.instrumentRank("支付宝花呗"))
        assertEquals(3, BillMerger.instrumentRank("招商银行信用卡"))
        assertEquals(2, BillMerger.instrumentRank("工商银行(1234)"))
        assertEquals(2, BillMerger.instrumentRank("微信零钱"))
        assertEquals(1, BillMerger.instrumentRank("微信支付"))
        assertEquals(1, BillMerger.instrumentRank("工商银行"))
        assertEquals(0, BillMerger.instrumentRank(""))
    }

    @Test fun huabeiFromAlipayBeatsLongerBankName() {
        assertEquals("支付宝花呗", pick("工商银行储蓄卡(1234)", "支付宝花呗"))
        assertEquals("支付宝花呗", pick("支付宝花呗", "工商银行储蓄卡(1234)"))
    }

    @Test fun bankCardBeatsGenericWallet() {
        assertEquals("工商银行(1234)", pick("工商银行(1234)", "微信支付"))
        assertEquals("工商银行(1234)", pick("微信支付", "工商银行(1234)"))
    }

    @Test fun tieKeepsParentAndKnownAssetStillWins() {
        assertEquals("工商银行", pick("建设银行", "工商银行"))
        assertEquals("微信支付", pick("工商银行(1234)", "微信支付", known = listOf("微信支付")))
    }
}
