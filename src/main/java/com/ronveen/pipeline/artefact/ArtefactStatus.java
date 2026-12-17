package com.ronveen.pipeline.artefact;

public enum ArtefactStatus {
    NOT_STARTED("Not Started"),
    IN_PROGRESS("In Progress"),
    REVIEW("Review"),
    DONE("Done");

    private final String displayName;

    ArtefactStatus(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public ArtefactStatus next() {
        return switch (this) {
            case NOT_STARTED -> IN_PROGRESS;
            case IN_PROGRESS -> REVIEW;
            case REVIEW -> DONE;
            case DONE -> NOT_STARTED;
        };
    }
}
