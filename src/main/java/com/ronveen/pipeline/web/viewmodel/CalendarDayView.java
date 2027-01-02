package com.ronveen.pipeline.web.viewmodel;

import java.time.LocalDate;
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
}
