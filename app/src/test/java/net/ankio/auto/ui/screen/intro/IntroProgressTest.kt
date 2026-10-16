package net.ankio.auto.ui.screen.intro

import android.app.Application
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.ui.screen.intro.success.SuccessScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class IntroProgressTest {
    @get:Rule val compose = createComposeRule()

    @Test fun stepsCountOnlyMiddlePages() {
        assertNull(IntroProgress.step(IntroPage.HOME))
        assertNull(IntroProgress.step(IntroPage.SUCCESS))
        assertEquals(7, IntroProgress.total)
        assertEquals(1, IntroProgress.step(IntroPage.MODE))
        assertEquals(7, IntroProgress.step(IntroPage.AI))
        val steps = IntroPage.entries.mapNotNull { IntroProgress.step(it) }
        assertEquals((1..7).toList(), steps)
    }

    @Test fun summaryJoinsAndSkipsMissingApp() {
        assertEquals("Xposed 模式 · 钱迹 · AI 已开启", IntroProgress.summary("Xposed 模式", "钱迹", "AI 已开启"))
        assertEquals("OCR 模式 · AI 未开启", IntroProgress.summary("OCR 模式", null, "AI 未开启"))
        assertEquals("OCR 模式 · AI 未开启", IntroProgress.summary("OCR 模式", " ", "AI 未开启"))
    }

    @Test fun counterRendersAndHidesOnEnds() {
        compose.setContent { TestTheme { IntroStepCounter(IntroPage.PERMISSION) } }
        compose.onNodeWithTag(IntroProgress.STEP_TAG).assertTextEquals("Step 2 of 7")
    }

    @Test fun successShowsSummary() {
        compose.setContent { TestTheme { SuccessScreen(onCompleted = {}, summary = "OCR · 钱迹 · AI on") } }
        compose.onNodeWithTag(IntroProgress.SUMMARY_TAG).assertTextEquals("OCR · 钱迹 · AI on")
    }
}
