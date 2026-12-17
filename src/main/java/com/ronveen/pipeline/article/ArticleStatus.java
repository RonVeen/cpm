package com.ronveen.pipeline.article;

public enum ArticleStatus {
    IDEA("Idea"),
    DRAFT("Draft"),
    REVIEW("Review"),
    PUBLISHED("Published");

    private final String displayName;

    ArticleStatus(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
