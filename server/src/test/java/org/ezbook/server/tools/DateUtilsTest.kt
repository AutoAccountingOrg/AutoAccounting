package org.ezbook.server.tools

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class DateUtilsTest {
    private lateinit var saved: TimeZone

    @Before fun setUp() {
        saved = TimeZone.getDefault(); TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"))
    }

    @After fun tearDown() = TimeZone.setDefault(saved)

    private fun at(y: Int, m: Int, d: Int, h: Int = 0, mi: Int = 0, s: Int = 0): Long =
        Calendar.getInstance().apply { clear(); set(y, m - 1, d, h, mi, s) }.timeInMillis

    private val year get() = Calendar.getInstance().get(Calendar.YEAR)

    @Test fun epochNumbers() {
        assertEquals(1792061335655L, DateUtils.toEpochMillis("1792061335655"))
        assertEquals(1792061335000L, DateUtils.toEpochMillis("1792061335"))
        assertEquals(1792061335L, DateUtils.toEpochSeconds("1792061335655"))
    }

    @Test(expected = IllegalArgumentException::class) fun emptyThrows() { DateUtils.toEpochMillis("  ") }
    @Test(expected = IllegalArgumentException::class) fun shortNumberThrows() { DateUtils.toEpochMillis("12345") }
    @Test(expected = IllegalArgumentException::class) fun invalidDateThrows() { DateUtils.toEpochMillis("2025-02-30 10:00") }

    @Test fun isoAndCommon() {
        assertEquals(at(2026, 10, 15, 18, 50, 30), DateUtils.toEpochMillis("2026-10-15 18:50:30"))
        assertEquals(at(2026, 10, 15, 18, 50, 30), DateUtils.toEpochMillis("2026-10-15T18:50:30+08:00"))
        assertEquals(at(2026, 10, 15, 18, 50), DateUtils.toEpochMillis("2026/10/15 18:50"))
        assertEquals(at(2026, 10, 15, 18, 50, 30), DateUtils.toEpochMillis("20261015 185030"))
        assertEquals(at(2024, 2, 29), DateUtils.toEpochMillis("2024-02-29"))
        assertEquals(at(2026, 10, 15), DateUtils.toEpochMillis("2026-10-15"))
    }

    @Test fun chineseFormats() {
        assertEquals(at(2026, 10, 15, 18, 50), DateUtils.toEpochMillis("2026年10月15日 18:50"))
        assertEquals(at(2026, 10, 15, 18, 50), DateUtils.toEpochMillis("2026年10月15日18时50分"))
        assertEquals(at(year, 10, 15, 18, 50), DateUtils.toEpochMillis("10月15日18:50"))
        assertEquals(at(2026, 10, 15, 9, 5, 7), DateUtils.toEpochMillis("2026年10月15日 09时05分07秒"))
    }

    @Test fun fractionalSecondsAndZone() {
        assertEquals(at(2026, 10, 15, 18, 50, 30), DateUtils.toEpochMillis("2026-10-15 18:50:30.123"))
        assertEquals(at(2026, 10, 15, 18, 50, 30), DateUtils.toEpochMillis("2026-10-15T18:50:30.5Z"))
        assertEquals(at(2026, 10, 15, 18, 50), DateUtils.toEpochMillis("2026-10-15 18:50-0700"))
    }

    @Test fun dayMonthOrder() {
        assertEquals(at(2026, 10, 25), DateUtils.toEpochMillis("25-10-2026"))
        assertEquals(at(2026, 10, 25), DateUtils.toEpochMillis("10-25-2026"))
        assertEquals(at(2026, 3, 4), DateUtils.toEpochMillis("03-04-26"))
    }
}
