package com.ronveen.pipeline.category;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Table("categories")
public record Category(
        @Id Long id,
        String name,
        String colorHex,
        Instant createdAt
) {
    public static final String DEFAULT_COLOR_HEX = "#64748B";

    public static Category create(String name, String colorHex, Instant createdAt) {
        String normalizedColor = (colorHex == null || colorHex.isBlank())
                ? DEFAULT_COLOR_HEX
                : colorHex.trim();
        return new Category(null, name.trim(), normalizedColor, createdAt);
    }

    public Category withUpdated(String name, String colorHex) {
        String normalizedColor = (colorHex == null || colorHex.isBlank())
                ? this.colorHex
                : colorHex.trim();
        return new Category(this.id, name.trim(), normalizedColor, this.createdAt);
    }
}
