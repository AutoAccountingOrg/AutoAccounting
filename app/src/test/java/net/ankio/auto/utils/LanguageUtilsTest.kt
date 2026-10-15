package net.ankio.auto.utils

import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = android.app.Application::class)
class LanguageUtilsTest {
    @Test fun wrapAppliesChosenLocaleWithoutMutatingBase() {
        val base = ApplicationProvider.getApplicationContext<Context>()
        val before = base.resources.configuration.locales[0]
        val zh = LanguageUtils.wrap(base, "zh")
        assertEquals("zh", zh.resources.configuration.locales[0].language)
        assertEquals(before, base.resources.configuration.locales[0])
    }

    @Test fun baseActivityAppliesLanguage() {
        val src = File("src/main/java/net/ankio/auto/ui/api/BaseComposeActivity.kt").readText()
        assertTrue(src.contains("LanguageUtils.initAppLanguage"))
    }
}
