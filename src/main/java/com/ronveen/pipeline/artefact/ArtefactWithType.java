package com.ronveen.pipeline.artefact;

import java.util.Objects;

public record ArtefactWithType(
        ArticleArtefact artefact,
        ArtefactType type
) {
    public ArtefactWithType {
        Objects.requireNonNull(artefact, "artefact must not be null");
        Objects.requireNonNull(type, "type must not be null");
    }

    public boolean hasCode(String code) {
        return type.hasCode(code);
    }
}
