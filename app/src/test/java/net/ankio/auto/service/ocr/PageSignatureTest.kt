package net.ankio.auto.service.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageSignatureTest {
    private val payment = PageSignature("com.tencent.mm", "PayUI", "Frame[Amount]")

    @Test
    fun matchesOnlySamePackageActivityAndStructure() {
        val saved = listOf(payment)
        assertTrue(PageSignatureManager.matches(payment.copy(addedAt = 0), saved))
        assertFalse(PageSignatureManager.matches(payment.copy(packageName = "other"), saved))
        assertFalse(PageSignatureManager.matches(payment.copy(activityName = "ChattingMainUI"), saved))
        assertFalse(PageSignatureManager.matches(payment.copy(structureFingerprint = "Chat"), saved))
        assertFalse(PageSignatureManager.matches(payment.copy(structureFingerprint = ""), saved))
    }

    @Test
    fun legacySignatureStillRequiresSameActivityAndPackage() {
        val saved = listOf(PageSignature(payment.packageName, payment.activityName))
        assertTrue(PageSignatureManager.matches(payment, saved))
        assertFalse(PageSignatureManager.matches(payment.copy(activityName = "ChattingMainUI"), saved))
        assertFalse(PageSignatureManager.matches(payment.copy(packageName = "other"), saved))
    }

    @Test
    fun packageAloneCannotBeRememberedOrMatched() {
        val empty = PageSignature(payment.packageName, " ", "")
        assertFalse(empty.isValid())
        assertFalse(PageSignatureManager.matches(empty.copy(structureFingerprint = "Tree"), listOf(empty)))
        assertTrue(payment.copy(activityName = "").isValid())
        assertFalse(payment.copy(packageName = "").isValid())
    }

    @Test
    fun rejectsSelfAndSecurityOverlays() {
        val self = "net.ankio.auto.debug"
        listOf(self, "net.ankio.auto", "com.oplus.safecenter", "com.coloros.safecenter",
            "com.miui.securitycenter", "com.huawei.systemmanager", "com.vivo.permissionmanager",
            "com.samsung.android.lool", "com.android.systemui", "com.miui.home"
        ).forEach { assertFalse(it, OcrWindow.accepts(it, self)) }
        assertTrue(OcrWindow.accepts(payment.packageName, self))
    }

    @Test
    fun transientWindowsNeverTransferActivityBetweenApps() {
        listOf(null, "", "android.widget.TextView", "android.view.View",
            "android.inputmethodservice.SoftInputWindow", "androidx.appcompat.app.AlertDialog", "Dialog"
        ).forEach {
            assertEquals(payment, OcrWindow.update(payment, payment.packageName, it))
            val next = OcrWindow.update(payment, "other", it)
            assertEquals("other", next.packageName)
            assertEquals("", next.activityName)
            assertEquals("", next.structureFingerprint)
        }
        val chat = OcrWindow.update(payment, payment.packageName, "ChattingMainUI")
        assertEquals("ChattingMainUI", chat.activityName)
        assertEquals("", chat.structureFingerprint)
        assertEquals("PayUI", payment.activityName)
    }
}
