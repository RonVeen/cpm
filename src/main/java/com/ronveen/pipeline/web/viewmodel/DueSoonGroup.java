package com.ronveen.pipeline.web.viewmodel;

import java.util.List;

public record DueSoonGroup(
        String key,
        String title,
        String badgeClasses,
        List<DueSoonItemView> items
) {
}
