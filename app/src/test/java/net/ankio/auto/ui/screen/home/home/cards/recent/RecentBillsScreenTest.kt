package net.ankio.auto.ui.screen.home.home.cards.recent

import android.app.Application
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import net.ankio.auto.testing.TestTheme
import net.ankio.auto.ui.models.OrderGroup
import org.ezbook.server.db.model.BillInfoModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = Application::class)
class RecentBillsScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun bill(id: Long, t: Long) = BillInfoModel().apply { this.id = id; time = t; money = 1.0; shopName = "Shop$id" }

    @Test fun picksNewestFirst() {
        val g = listOf(OrderGroup("a", listOf(bill(1, 10), bill(2, 30))), OrderGroup("b", listOf(bill(3, 20))))
        assertEquals(listOf(2L, 3L), recentBills(g, 2).map { it.id })
    }

    @Test fun emptyAndRowsClick() {
        var opened = 0L
        compose.setContent { TestTheme { RecentBillsCard(listOf(bill(5, 1), bill(6, 2)), net.ankio.auto.ui.screen.common.BillRowPrefs(false, "CNY", false, false, false, false, true)) { opened = it.id } } }
        compose.onNodeWithTag(RecentBillsTags.row(6), useUnmergedTree = true).assertExists()
        compose.onNodeWithTag(RecentBillsTags.EMPTY, useUnmergedTree = true).assertDoesNotExist()
        compose.onNodeWithTag(RecentBillsTags.row(5), useUnmergedTree = true).performClick()
        assertEquals(5L, opened)
    }

    @Test fun emptyHint() {
        compose.setContent { TestTheme { RecentBillsCard(emptyList()) {} } }
        compose.onNodeWithTag(RecentBillsTags.EMPTY, useUnmergedTree = true).assertExists()
    }
}
