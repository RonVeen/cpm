package com.ronveen.pipeline.artefact;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("artefact_types")
public record ArtefactType(
        @Id Long id,
        String code,
        String name,
        int defaultOffsetDays,
        int sortOrder,
        boolean active
) {
    public static ArtefactType createCustom(String name, int defaultOffsetDays, int sortOrder) {
        return new ArtefactType(null, null, name.trim(), defaultOffsetDays, sortOrder, true);
    }

    public boolean hasCode(String expectedCode) {
        return expectedCode != null && expectedCode.equals(this.code);
    }

    public ArtefactType withUpdated(String name, int defaultOffsetDays, int sortOrder, boolean active) {
        return new ArtefactType(this.id, this.code, name.trim(), defaultOffsetDays, sortOrder, active);
    }
}
