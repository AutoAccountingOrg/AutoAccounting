package org.ezbook.server.tools

import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecategorizeTest {
    @Test fun sameBillIsNotCategorizedTwice() {
        val b = BillInfoModel()
        assertFalse(needsRecategorize(b, b))
    }

    @Test fun mergedParentIsCategorized() {
        assertTrue(needsRecategorize(BillInfoModel(), BillInfoModel()))
    }
}
