package com.ronveen.pipeline.web.viewmodel;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public record CalendarPageView(
        YearMonth month,
        YearMonth previousMonth,
        YearMonth nextMonth,
        YearMonth currentMonth,
        LocalDate today,
        List<List<CalendarDayView>> weeks,
        int visibleContentItemCount,
        int visibleDeliverableCount
) {
    private static final DateTimeFormatter MONTH_YEAR = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH);

    public String monthLabel() {
        return MONTH_YEAR.format(month);
    }

    public boolean isCurrentMonth() {
        return month.equals(currentMonth);
    }
}
