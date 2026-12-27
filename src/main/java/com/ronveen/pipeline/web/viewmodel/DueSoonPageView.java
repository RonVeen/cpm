package com.ronveen.pipeline.web.viewmodel;

import java.time.LocalDate;
import java.util.List;

public record DueSoonPageView(
        List<DueSoonGroup> groups,
        int totalOpenCount,
        LocalDate today
) {
}
