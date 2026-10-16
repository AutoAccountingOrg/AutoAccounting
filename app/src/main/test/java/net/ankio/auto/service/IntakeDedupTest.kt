package net.ankio.auto.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IntakeDedupTest {
    private var now = 1_000_000L
    private val d = IntakeDedup(noticeTtlMs = 600_000, smsTtlMs = 120_000) { now }

    @Test fun repostOfSameNotificationIsDropped() {
        assertTrue(d.firstNotice("com.tencent.mm", "0|mm|1|null|1", 500, "微信支付", "已支付¥23.40"))
        now += 5_000
        assertFalse(d.firstNotice("com.tencent.mm", "0|mm|1|null|1", 500, "微信支付", "已支付¥23.40"))
    }

    @Test fun twoRealPaymentsWithIdenticalTextAreKept() {
        assertTrue(d.firstNotice("com.tencent.mm", "0|mm|1|null|1", 500, "微信支付", "已支付¥23.40"))
        now += 10_000
        // 同 id 复用但 when 不同 -> 新事件
        assertTrue(d.firstNotice("com.tencent.mm", "0|mm|1|null|1", 10_500, "微信支付", "已支付¥23.40"))
        // 不同通知 id、同 when 也视为不同事件
        assertTrue(d.firstNotice("com.tencent.mm", "0|mm|2|null|1", 10_500, "微信支付", "已支付¥23.40"))
    }

    @Test fun smsSharedAcrossPathsAndWhitespaceInsensitive() {
        val body = "您尾号1234卡10月16日12:04支出58.00元，余额900.00元。【工商银行】"
        assertTrue(d.firstSms(body))
        assertFalse(d.firstSms(" $body\n"))
        // 余额不同 -> 真实的第二笔
        assertTrue(d.firstSms(body.replace("900.00", "842.00")))
    }

    @Test fun entriesExpireAfterTtl() {
        assertTrue(d.firstSms("x"))
        now += 121_000
        assertTrue(d.firstSms("x"))
    }
}
