package com.ronveen.pipeline.article;

public enum ArticleType {
    ARTICLE("Article", "ART"),
    BLOG("Blog", "BLOG"),
    CONFERENCE_TALK("Conference Talk", "TALK"),
    MAGAZINE("Magazine", "MAG"),
    SOCIAL("Social", "SOC"),
    PRESENTATION("Presentation", "PRES"),
    VIDEO("Video", "VID"),
    WEBSITE("Website", "WEB"),
    SERIES("Series", "SER");

    private final String displayName;
    private final String keyPrefix;

    ArticleType(String displayName, String keyPrefix) {
        this.displayName = displayName;
        this.keyPrefix = keyPrefix;
    }

    public String displayName() {
        return displayName;
    }

    public String keyPrefix() {
        return keyPrefix;
    }
}
