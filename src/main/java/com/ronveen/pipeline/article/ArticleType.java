package com.ronveen.pipeline.article;

public enum ArticleType {
    ARTICLE("Article"),
    BLOG("Blog"),
    CONFERENCE_TALK("Conference Talk"),
    MAGAZINE("Magazine"),
    SOCIAL("Social"),
    PRESENTATION("Presentation"),
    VIDEO("Video"),
    WEBSITE("Website"),
    SERIES("Series");

    private final String displayName;

    ArticleType(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
