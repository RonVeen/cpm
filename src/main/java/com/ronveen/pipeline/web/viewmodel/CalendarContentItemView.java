package com.ronveen.pipeline.web.viewmodel;

import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.article.ArticleStatus;

public record CalendarContentItemView(
        Article article,
        boolean hasOverdueDeliverable
) {
    public boolean isPublished() {
        return article.status() == ArticleStatus.PUBLISHED;
    }
}
