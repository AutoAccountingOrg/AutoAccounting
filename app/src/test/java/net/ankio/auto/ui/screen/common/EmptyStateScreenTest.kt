package net.ankio.auto.ui.screen.common

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import net.ankio.auto.testing.TestTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class EmptyStateScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsTitleHintAndAction() {
        var clicked = 0
        compose.setContent { TestTheme { EmptyState("No rules", hint = "Create one", actionLabel = "Go", onAction = { clicked++ }) } }
        compose.onNodeWithTag(ListTags.EMPTY).assertTextEquals("No rules")
        compose.onNodeWithTag(EmptyStateTags.HINT).assertTextEquals("Create one")
        compose.onNodeWithTag(EmptyStateTags.ACTION).performClick()
        assertEquals(1, clicked)
    }

    /** 空态不撑满容器（避免大片留白），compact 更矮 */
    @Test fun staysCompactInTallContainer() {
        var compact = false
        compose.setContent { TestTheme { Column(Modifier.height(900.dp)) { EmptyHint(hint = "h", compact = compact) } } }
        val normal = compose.onNodeWithTag(EmptyStateTags.ROOT).getUnclippedBoundsInRoot().height
        assertTrue("normal=$normal", normal.value < 320f)
    }

    @Test fun compactIsShorter() {
        compose.setContent { TestTheme { Column { EmptyHint(Modifier, "a", compact = true) } } }
        val h = compose.onNodeWithTag(EmptyStateTags.ROOT).getUnclippedBoundsInRoot().height
        assertTrue("compact=$h", h.value < 160f)
    }
}

/** 规则、账单、子账单空态使用专属文案而非通用“空” */
class EmptyStateUsageTest {
    private fun src(p: String) = File("src/main/java/net/ankio/auto/ui/screen/$p").readText()

    @Test fun keyScreensUseSpecificEmptyCopy() {
        assertEquals(2, Regex("R.string.empty_rule_title").findAll(src("rule/RuleManageScreen.kt")).count())
        assertTrue(src("bill/BillScreen.kt").contains("R.string.empty_bill_title"))
        assertTrue(src("billmore/BillMore.kt").contains("R.string.empty_bill_more_title"))
    }

    @Test fun emptyHintDelegatesToSharedComponent() {
        val s = src("common/ListScaffold.kt")
        assertTrue(s.contains("EmptyState(") && !s.contains("R.string.empty_text"))
    }
}
