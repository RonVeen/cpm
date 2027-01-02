package com.ronveen.pipeline.web.viewmodel;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.List;

public record CalendarDayView(
        LocalDate date,
        boolean inCurrentMonth,
        boolean today,
        List<CalendarContentItemView> contentItems,
        List<CalendarDeliverableItemView> deliverables
) {
    public boolean hasEntries() {
        return !contentItems.isEmpty() || !deliverables.isEmpty();
    }

    public int isoWeekNumber() {
        return date.get(WeekFields.ISO.weekOfWeekBasedYear());
    }
}
