package com.ronveen.pipeline.health;

import java.util.Objects;
import java.util.UUID;

public record PipelineWarning(
        WarningCode code,
        WarningSeverity severity,
        String message,
        UUID artefactId
) {
    public PipelineWarning {
        Objects.requireNonNull(code, "code must not be null");
        Objects.requireNonNull(severity, "severity must not be null");
        Objects.requireNonNull(message, "message must not be null");
    }

    public PipelineWarning(WarningCode code, WarningSeverity severity, String message) {
        this(code, severity, message, null);
    }
}
