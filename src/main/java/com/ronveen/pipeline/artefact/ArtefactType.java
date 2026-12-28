package com.ronveen.pipeline.artefact;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.text.Normalizer;
import java.util.Locale;

@Table("artefact_types")
public record ArtefactType(
        @Id Long id,
        String code,
        String name,
        int defaultOffsetDays,
        int sortOrder,
        boolean active
) {
    public static final int MAX_CODE_LENGTH = 50;

    public static String generateCode(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Artefact type name must not be blank.");
        }
        String normalized = Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toUpperCase(Locale.ROOT)
                .replaceAll("[^A-Z0-9]", "");
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Artefact type name must contain at least one letter or digit.");
        }
        return normalized.length() > MAX_CODE_LENGTH
                ? normalized.substring(0, MAX_CODE_LENGTH)
                : normalized;
    }

    public static ArtefactType createCustom(String name, int defaultOffsetDays, int sortOrder) {
        String trimmedName = name.trim();
        return new ArtefactType(null, generateCode(trimmedName), trimmedName, defaultOffsetDays, sortOrder, true);
    }

    public boolean hasCode(String expectedCode) {
        return expectedCode != null && expectedCode.equals(this.code);
    }

    public ArtefactType withCode(String newCode) {
        return new ArtefactType(this.id, newCode, this.name, this.defaultOffsetDays, this.sortOrder, this.active);
    }

    public ArtefactType withUpdated(String name, int defaultOffsetDays, int sortOrder, boolean active) {
        String trimmedName = name.trim();
        String effectiveCode = (this.code == null || this.code.isBlank())
                ? generateCode(trimmedName)
                : this.code;
        return new ArtefactType(this.id, effectiveCode, trimmedName, defaultOffsetDays, sortOrder, active);
    }
}
