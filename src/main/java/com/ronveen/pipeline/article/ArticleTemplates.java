package com.ronveen.pipeline.article;

import java.util.List;
import java.util.Objects;

public final class ArticleTemplates {

    private ArticleTemplates() {
    }

    public static List<String> defaultArtefactCodes(ArticleType type) {
        Objects.requireNonNull(type, "ArticleType must not be null");
        return switch (type) {
            case ARTICLE, BLOG, SERIES -> List.of("BLOG", "LINKEDIN", "MEDIUM", "SUBSTACK");
            case VIDEO -> List.of("YOUTUBE", "IMAGES", "LINKEDIN");
            case SOCIAL, CONFERENCE_TALK, PRESENTATION, MAGAZINE, WEBSITE -> List.of("LINKEDIN");
        };
    }
}
