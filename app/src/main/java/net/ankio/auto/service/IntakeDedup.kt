package net.ankio.auto.service

import org.ezbook.server.tools.MD5HashTable

/**
 * 数据入口去重：用事件身份而非纯文本识别「同一事件的重复投递」。
 *
 * - 通知：系统通知 key + 应用设置的 when（同一事件更新/重发时保持不变），
 *   两笔文本完全相同但时间不同的真实交易会被保留。
 * - 短信：按正文（去空白）识别，短信广播与短信应用通知两条路径共享，
 *   银行短信正文通常含余额/卡尾号，真实的两笔交易正文不同。
 */
class IntakeDedup(
    noticeTtlMs: Long = 10 * 60_000L,
    smsTtlMs: Long = 2 * 60_000L,
    clock: () -> Long = { System.currentTimeMillis() }
) {
    private val notices = MD5HashTable(noticeTtlMs, clock)
    private val sms = MD5HashTable(smsTtlMs, clock)

    /** 首次出现返回 true（并记录），重复返回 false */
    @Synchronized
    fun firstNotice(pkg: String, sbnKey: String?, whenMs: Long, title: String, text: String): Boolean =
        firstSeen(notices, noticeKey(pkg, sbnKey, whenMs, title, text))

    @Synchronized
    fun firstSms(body: String): Boolean = firstSeen(sms, smsKey(body))

    private fun firstSeen(table: MD5HashTable, key: String): Boolean {
        if (table.contains(key)) return false
        table.put(key)
        return true
    }

    companion object {
        /** 进程内共享实例：通知监听与短信广播共用 */
        val shared = IntakeDedup()

        internal fun noticeKey(pkg: String, sbnKey: String?, whenMs: Long, title: String, text: String) =
            "n|$pkg|${sbnKey.orEmpty()}|$whenMs|$title|$text"

        internal fun smsKey(body: String) = "s|" + body.replace(Regex("\\s+"), "")
    }
}
