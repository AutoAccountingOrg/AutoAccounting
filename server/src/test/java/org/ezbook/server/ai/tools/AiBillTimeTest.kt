package org.ezbook.server.ai.tools

import org.junit.Assert.assertEquals
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Locale

class AiBillTimeTest {
    private val f = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.CHINA)
    private fun t(s: String) = f.parse(s)!!.time
    private val ref = t("2026-10-15 18:48:55")

    @Test fun missingTimeUsesReference() = assertEquals(ref, resolveAiBillTime("", null, ref))

    @Test fun wrongYearFarAwayUsesReference() =
        assertEquals(ref, resolveAiBillTime("2023-08-15 18:50:35", t("2023-08-15 18:50:35"), ref))

    @Test fun closeTimeIsKept() =
        assertEquals(t("2026-10-15 18:50:00"), resolveAiBillTime("2026-10-15 18:50:00", t("2026-10-15 18:50:00"), ref))

    @Test fun yearlessTextGetsReferenceYear() =
        assertEquals(t("2026-10-15 18:50:00"), resolveAiBillTime("10-15 18:50", t("1970-10-15 18:50:00"), ref))

    @Test fun yearlessAcrossNewYearUsesPreviousYear() {
        val r = t("2026-01-01 00:10:00")
        assertEquals(t("2025-12-31 23:50:00"), resolveAiBillTime("12-31 23:50", t("1970-12-31 23:50:00"), r))
    }

    @Test fun referenceFromRawDataT() {
        assertEquals(1792061335655L, referenceTimeOf("""{"sender":"95588","body":"x","t":1792061335655}""", 1L))
        assertEquals(5L, referenceTimeOf("plain text", 5L))
    }
}
