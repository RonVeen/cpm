package com.ronveen.pipeline.article;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.MappedCollection;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Table("articles")
public record Article(
        @Id UUID id,
        String referenceKey,
        String title,
        String slug,
        ArticleType type,
        ArticleStatus status,
        LocalDate targetPublishDate,
        String canonicalUrl,
        String notes,
        boolean archived,
        Instant createdAt,
        Instant updatedAt,
        @MappedCollection(idColumn = "article_id")
        Set<ArticleCategoryRef> categories
) {
    public Article {
        categories = (categories == null)
                ? Set.of()
                : Collections.unmodifiableSet(new LinkedHashSet<>(categories));
    }

    public static Article create(
            String referenceKey,
            String title,
            String slug,
            ArticleType type,
            ArticleStatus status,
            LocalDate targetPublishDate,
            String canonicalUrl,
            String notes,
            Collection<Long> categoryIds,
            Instant now
    ) {
        Objects.requireNonNull(type, "type must not be null");
        ArticleStatus resolvedStatus = (status == null) ? ArticleStatus.IDEA : status;
        return new Article(
                null,
                normalizeRequired(referenceKey, "referenceKey"),
                normalizeRequired(title, "title"),
                normalizeOptional(slug),
                type,
                resolvedStatus,
                targetPublishDate,
                normalizeOptional(canonicalUrl),
                normalizeOptional(notes),
                false,
                now,
                now,
                toCategoryRefs(categoryIds)
        );
    }

    public Article withUpdated(
            String title,
            String slug,
            ArticleType type,
            ArticleStatus status,
            LocalDate targetPublishDate,
            String canonicalUrl,
            String notes,
            Collection<Long> categoryIds,
            Instant now
    ) {
        Objects.requireNonNull(type, "type must not be null");
        Objects.requireNonNull(status, "status must not be null");
        return new Article(
                this.id,
                this.referenceKey,
                normalizeRequired(title, "title"),
                normalizeOptional(slug),
                type,
                status,
                targetPublishDate,
                normalizeOptional(canonicalUrl),
                normalizeOptional(notes),
                this.archived,
                this.createdAt,
                now,
                toCategoryRefs(categoryIds)
        );
    }

    public Article withArchived(boolean archived, Instant now) {
        return new Article(
                this.id,
                this.referenceKey,
                this.title,
                this.slug,
                this.type,
                this.status,
                this.targetPublishDate,
                this.canonicalUrl,
                this.notes,
                archived,
                this.createdAt,
                now,
                this.categories
        );
    }

    public Set<Long> categoryIds() {
        return categories.stream()
                .map(ArticleCategoryRef::categoryId)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Set<ArticleCategoryRef> toCategoryRefs(Collection<Long> categoryIds) {
        if (categoryIds == null || categoryIds.isEmpty()) {
            return Set.of();
        }
        return categoryIds.stream()
                .filter(Objects::nonNull)
                .map(ArticleCategoryRef::new)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private static String normalizeRequired(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank.");
        }
        return value.trim();
    }

    private static String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
