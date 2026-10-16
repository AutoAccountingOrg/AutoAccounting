package org.ezbook.server.tools

import org.junit.Assert.assertEquals
import org.junit.Test

class RoundAmountTest {
    @Test fun halfUpOnDecimalValue() {
        assertEquals(12.35, 12.345.roundAmount(), 0.0)
        assertEquals(0.13, 0.125.roundAmount(), 0.0)
        assertEquals(1.01, 1.005.roundAmount(), 0.0)
        assertEquals(23.46, 23.456.roundAmount(), 0.0)
        assertEquals(-2.35, (-2.345).roundAmount(), 0.0)
        assertEquals(100.0, 100.0.roundAmount(), 0.0)
        assertEquals(0.1, (0.1 + 0.2 - 0.2).roundAmount(), 0.0)
    }

    @Test fun nonFiniteUnchanged() {
        assertEquals(Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY.roundAmount(), 0.0)
        assert(Double.NaN.roundAmount().isNaN())
    }
}
