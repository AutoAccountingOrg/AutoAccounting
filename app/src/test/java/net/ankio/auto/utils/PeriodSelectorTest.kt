package net.ankio.auto.utils

import androidx.test.core.app.ApplicationProvider
import net.ankio.auto.testing.TestApp
import net.ankio.auto.utils.PeriodSelector.Period
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], application = TestApp::class)
class PeriodSelectorTest {
    private val app: TestApp = ApplicationProvider.getApplicationContext()

    private fun startOf(p: Period): Calendar = Calendar.getInstance().apply {
        timeInMillis = PeriodSelector.calculatePeriodData(app, p).startTime
    }

    private fun midnight(c: Calendar) = c.get(Calendar.HOUR_OF_DAY) == 0 && c.get(Calendar.MINUTE) == 0 &&
        c.get(Calendar.SECOND) == 0 && c.get(Calendar.MILLISECOND) == 0

    private fun daysAgo(c: Calendar): Int {
        val today = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        return Math.round((today.timeInMillis - c.timeInMillis) / 86_400_000.0).toInt()
    }

    @Test fun rollingWindowsIncludeTodayAndStartAtMidnight() {
        assertEquals(6, daysAgo(startOf(Period.LAST_WEEK)))      // 7 天含今天
        assertEquals(29, daysAgo(startOf(Period.LAST_30_DAYS)))
        assertEquals(364, daysAgo(startOf(Period.LAST_YEAR)))
        Period.entries.filter { it != Period.CUSTOM }.forEach { assertTrue(it.name, midnight(startOf(it))) }
    }

    @Test fun calendarPeriodsAndLabels() {
        val m = startOf(Period.THIS_MONTH)
        assertEquals(1, m.get(Calendar.DAY_OF_MONTH))
        val y = startOf(Period.THIS_YEAR)
        assertEquals(Calendar.JANUARY, y.get(Calendar.MONTH)); assertEquals(1, y.get(Calendar.DAY_OF_MONTH))
        assertEquals(Calendar.getInstance().get(Calendar.YEAR), y.get(Calendar.YEAR))
        val before = System.currentTimeMillis()
        Period.entries.forEach {
            val d = PeriodSelector.calculatePeriodData(app, it)
            assertEquals(it, d.type)
            assertTrue(d.displayName.isNotBlank())
            assertTrue("end is now", d.endTime >= before && d.startTime <= d.endTime)
        }
        val labels = Period.entries.map { PeriodSelector.calculatePeriodData(app, it).displayName }
        assertEquals("labels distinct", labels.size, labels.toSet().size)
    }
}
