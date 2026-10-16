package com.mutangtech.qianji.filter.filters;

import java.util.Calendar;

/** 钱迹 DateFilter 的最小宿主替身（测试用），按宿主语义实现月/年/季度/区间/flag */
public class DateFilter {
    public int year = -1, month = -1, flag = -1, quarter = -1;
    public Calendar start, end;
    public DateFilter() {}

    public static DateFilter copy(DateFilter o) { DateFilter d = new DateFilter(); d.year = o.year; d.month = o.month; d.flag = o.flag; d.quarter = o.quarter; d.start = o.start; d.end = o.end; return d; }
    public static DateFilter newAllFilter() { DateFilter d = new DateFilter(); d.flag = 103; return d; }
    public static DateFilter newMonthFilter() { Calendar c = Calendar.getInstance(); return newMonthFilter(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1); }
    public static DateFilter newMonthFilter(int y, int m) { DateFilter d = new DateFilter(); d.setMonthFilter(y, m); return d; }
    public static DateFilter newMonthFromCalendar(Calendar c) { return newMonthFilter(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1); }
    public static DateFilter newQuarterFilter(int y, int q) { DateFilter d = new DateFilter(); d.year = y; d.quarter = q; return d; }
    public static DateFilter newYearFilter() { return newYearFilter(Calendar.getInstance().get(Calendar.YEAR)); }
    public static DateFilter newYearFilter(int y) { DateFilter d = new DateFilter(); d.setYearFilter(y); return d; }
    public static String getTitle(int flag, android.content.Context c) { return "title-" + flag; }

    public Calendar getStart() { return start; }
    public Calendar getEnd() { return end; }
    public long getStartInSecond() { return start == null ? 0 : start.getTimeInMillis() / 1000; }
    public long getEndInSecond() { return end == null ? 0 : end.getTimeInMillis() / 1000; }
    public String getKey() { return isDateRangeFilter() ? "date" : month > 0 ? "month" : "year"; }
    public int getMonth() { return month; }
    public int getYear() { return year; }
    public String getValue() { return isDateRangeFilter() ? getStartInSecond() + "," + getEndInSecond() : String.valueOf(year); }
    public boolean isAllTime() { return flag == 103; }
    public boolean isCurrentMonth() { Calendar c = Calendar.getInstance(); return year == c.get(Calendar.YEAR) && month == c.get(Calendar.MONTH) + 1; }
    public boolean isCurrentYear() { return year == Calendar.getInstance().get(Calendar.YEAR) && month < 0; }
    public boolean isDateRangeFilter() { return start != null && end != null; }
    public boolean isLastMonth() { Calendar c = Calendar.getInstance(); c.add(Calendar.MONTH, -1); return year == c.get(Calendar.YEAR) && month == c.get(Calendar.MONTH) + 1; }
    public boolean isLastYear() { return year == Calendar.getInstance().get(Calendar.YEAR) - 1 && month < 0; }
    public boolean isLatest1Years() { return flag == 101; }
    public boolean isMonthFilter() { return month > 0; }
    public boolean isQuarter() { return quarter > 0; }
    public boolean isThis2Years() { return flag == 102; }
    public boolean isThis3Years() { return flag == 104; }
    public boolean isValidate() { return flag > 0 || year > 0 || isDateRangeFilter(); }
    public boolean isYearFilter() { return year > 0 && month < 0 && quarter < 0; }
    public void setFlag(int f) { flag = f; year = month = quarter = -1; start = end = null; }
    public void setMonthFilter(int y, int m) { year = y; month = m; flag = -1; }
    public void setMonthFilter(Calendar c) { setMonthFilter(c.get(Calendar.YEAR), c.get(Calendar.MONTH) + 1); }
    public DateFilter newMonthSwitch(boolean prev) { Calendar c = Calendar.getInstance(); c.set(year, month - 1, 1); c.add(Calendar.MONTH, prev ? -1 : 1); return newMonthFromCalendar(c); }
    public void setTimeRangeFilter(Calendar s, Calendar e) { start = s; end = e; }
    public void setTimeRangeFilter(Calendar s, Calendar e, int f) { start = s; end = e; flag = f; }
    public void setYearFilter(int y) { year = y; month = -1; flag = -1; }
}
