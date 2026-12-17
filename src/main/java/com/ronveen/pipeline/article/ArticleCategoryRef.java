package com.ronveen.pipeline.article;

import org.springframework.data.relational.core.mapping.Table;

import java.util.Objects;

@Table("article_categories")
public record ArticleCategoryRef(Long categoryId) {

    public ArticleCategoryRef {
        Objects.requireNonNull(categoryId, "categoryId must not be null");
    }
}
