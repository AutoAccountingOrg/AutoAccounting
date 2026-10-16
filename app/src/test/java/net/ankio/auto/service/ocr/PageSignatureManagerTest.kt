package net.ankio.auto.service.ocr

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.constant.WorkMode
import net.ankio.auto.testing.TestApp
import net.ankio.auto.utils.PrefManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class PageSignatureManagerTest {
    private val app: TestApp = ApplicationProvider.getApplicationContext()

    @Before fun prefs() = PrefManager.useForTest(app.getSharedPreferences("ps", Context.MODE_PRIVATE).also { it.edit().clear().commit() })

    @Test fun addReplacesSameKeyRemoveAndMatchRules() {
        PageSignatureManager.add(PageSignature("com.a", "PayActivity", addedAt = 1))
        PageSignatureManager.add(PageSignature("com.a", "PayActivity", addedAt = 2))   // 同键覆盖
        PageSignatureManager.add(PageSignature("com.b", "Detail", "fp1"))
        assertEquals(2, PageSignatureManager.getAll().size)
        assertEquals(2L, PageSignatureManager.getAll().first { it.packageName == "com.a" }.addedAt)

        assertTrue("blank fingerprint matches any structure", PageSignatureManager.matches("com.a", "PayActivity", "whatever"))
        assertTrue(PageSignatureManager.matches("com.b", "Detail", "fp1"))
        assertFalse("fingerprint must match when recorded", PageSignatureManager.matches("com.b", "Detail", "fp2"))
        assertFalse(PageSignatureManager.matches("com.a", "Other"))

        assertEquals("com.b:Detail:fp1", PageSignature("com.b", "Detail", "fp1").key())
        assertEquals("com.c", PageSignature("com.c", "").key())
        PageSignatureManager.remove("com.a:PayActivity")
        assertEquals(listOf("com.b"), PageSignatureManager.getAll().map { it.packageName })
    }

    @Test fun corruptStorageYieldsEmptyList() {
        PrefManager.pageSignatures = "{not json"
        assertEquals(emptyList<PageSignature>(), PageSignatureManager.getAll())
        assertFalse(PageSignatureManager.matches("x", "y"))
    }

    @Test fun workModePredicates() {
        PrefManager.workMode = WorkMode.Ocr
        assertTrue(WorkMode.isOcr() && WorkMode.isOcrOrLSPatch() && !WorkMode.isXposedOrLSPatch())
        PrefManager.workMode = WorkMode.LSPatch
        assertTrue(WorkMode.isLSPatch() && WorkMode.isOcrOrLSPatch() && WorkMode.isXposedOrLSPatch())
        PrefManager.workMode = WorkMode.Xposed
        assertTrue(WorkMode.isXposed() && !WorkMode.isOcrOrLSPatch())
    }
}
