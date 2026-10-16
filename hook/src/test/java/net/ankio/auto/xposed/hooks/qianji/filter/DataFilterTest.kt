package net.ankio.auto.xposed.hooks.qianji.filter

import com.mutangtech.qianji.filter.filters.DateFilter
import net.ankio.auto.xposed.core.api.HookerManifest
import net.ankio.auto.xposed.core.api.PartHooker
import net.ankio.auto.xposed.core.utils.AppRuntime
import net.ankio.xposed.lib.dex.model.Clazz
import net.ankio.xposed.lib.dex.result.ClazzResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.util.Calendar

/** DataFilter 包装对宿主 DateFilter 的转发：类映射、参数/返回类型、链式 setter、类型守卫 */
class DataFilterTest {
    @Before fun manifest() {
        AppRuntime.classLoader = javaClass.classLoader!!
        AppRuntime.manifest = object : HookerManifest() {
            override val packageName = "com.mutangtech.qianji"
            override val appName = "钱迹"
            override fun hookLoadPackage() {}
            override var partHookers: MutableList<PartHooker> = mutableListOf()
            override var rules: MutableList<Clazz> = mutableListOf()
        }.apply { clazz[DataFilter.rule.name] = ClazzResult(DateFilter::class.java.name) }
    }

    @Test fun factoriesMapToHost() {
        val m = DataFilter.newMonthFilter(2026, 10)
        assertTrue(m.isMonthFilter()); assertEquals(2026, m.getYear()); assertEquals(10, m.getMonth())
        assertEquals("month", m.getKey())
        val y = DataFilter.newYearFilter(2025)
        assertTrue(y.isYearFilter()); assertEquals("2025", y.value())
        assertTrue(DataFilter.newAllFilter().isAllTime())
        assertTrue(DataFilter.newQuarterFilter(2026, DataFilter.QUARTER_3).isQuarter())
        assertTrue(DataFilter.newMonthFilter().isCurrentMonth())
        assertTrue(DataFilter.newYearFilter().isCurrentYear())
        val cal = Calendar.getInstance().apply { set(2024, Calendar.FEBRUARY, 3) }
        assertEquals(2, DataFilter.newMonthFromCalendar(cal).getMonth())
        val copy = DataFilter.copy(m)
        assertEquals(10, copy.getMonth())
        assertTrue("copy is a distinct host object", copy.toObject() !== m.toObject())
        assertTrue(DataFilter.newInstance().toObject() is DateFilter)
        assertEquals("title-101", DataFilter.getTitle(DataFilter.FLAG_LATEST_1_YEARS, android.content.ContextWrapper(null)))
    }

    @Test fun settersChainAndFlagsClearState() {
        val f = DataFilter.newMonthFilter(2026, 1)
        assertSame(f, f.setFlag(DataFilter.FLAG_THIS_2_YEARS))
        assertTrue(f.isThis2Years()); assertFalse(f.isMonthFilter()); assertEquals(-1, f.getYear())
        f.setFlag(DataFilter.FLAG_THIS_3_YEARS); assertTrue(f.isThis3Years())
        f.setFlag(DataFilter.FLAG_LATEST_1_YEARS); assertTrue(f.isLatest1Years())
        f.setYearFilter(Calendar.getInstance().get(Calendar.YEAR) - 1); assertTrue(f.isLastYear())
        val last = Calendar.getInstance().apply { add(Calendar.MONTH, -1) }
        f.setMonthFilter(last); assertTrue(f.isLastMonth())
        assertEquals(1, DataFilter.newMonthFilter(2026, 2).newMonthSwitch(true).getMonth())
        assertEquals(1, DataFilter.newMonthFilter(2025, 12).newMonthSwitch(false).getMonth())

        val s = Calendar.getInstance().apply { timeInMillis = 1_000_000L }
        val e = Calendar.getInstance().apply { timeInMillis = 5_000_000L }
        f.setTimeRangeFilter(s, e)
        assertTrue(f.isDateRangeFilter()); assertEquals("date", f.getKey())
        assertEquals(1000L, f.getStartInSecond()); assertEquals(5000L, f.getEndInSecond())
        assertEquals("1000,5000", f.value()); assertSame(s, f.getStart()); assertSame(e, f.getEnd())
        f.setTimeRangeFilter(s, e, DataFilter.FLAG_ALL); assertTrue(f.isAllTime() && f.isValidate())
    }

    @Test(expected = IllegalArgumentException::class) fun rejectsForeignObjects() {
        DataFilter.fromObject(Any())
    }
}
