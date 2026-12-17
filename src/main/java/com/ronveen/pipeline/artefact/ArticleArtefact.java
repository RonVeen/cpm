package com.ronveen.pipeline.artefact;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Table("article_artefacts")
public record ArticleArtefact(
        @Id UUID id,
        UUID articleId,
        Long artefactTypeId,
        ArtefactStatus status,
        LocalDate dueDate,
        boolean dateLocked,
        Instant completedAt,
        String externalUrl,
        String notes,
        Instant createdAt,
        Instant updatedAt
) {
    public static ArticleArtefact create(UUID articleId, Long artefactTypeId, LocalDate dueDate, Instant now) {
        return new ArticleArtefact(
                null,
                Objects.requireNonNull(articleId, "articleId must not be null"),
                Objects.requireNonNull(artefactTypeId, "artefactTypeId must not be null"),
                ArtefactStatus.NOT_STARTED,
                dueDate,
                false,
                null,
                null,
                null,
                now,
                now
        );
    }

    public ArticleArtefact withStatus(ArtefactStatus newStatus, Instant now) {
        Objects.requireNonNull(newStatus, "newStatus must not be null");
        Instant newCompletedAt;
        if (newStatus == ArtefactStatus.DONE) {
            newCompletedAt = (this.status == ArtefactStatus.DONE && this.completedAt != null)
                    ? this.completedAt
                    : now;
        } else {
            newCompletedAt = null;
        }
        return new ArticleArtefact(
                this.id,
                this.articleId,
                this.artefactTypeId,
                newStatus,
                this.dueDate,
                this.dateLocked,
                newCompletedAt,
                this.externalUrl,
                this.notes,
                this.createdAt,
                now
        );
    }

    public ArticleArtefact cycleStatus(Instant now) {
        return withStatus(this.status.next(), now);
    }

    public ArticleArtefact withCascadedDueDate(LocalDate newDueDate, Instant now) {
        return new ArticleArtefact(
                this.id,
                this.articleId,
                this.artefactTypeId,
                this.status,
                newDueDate,
                this.dateLocked,
                this.completedAt,
                this.externalUrl,
                this.notes,
                this.createdAt,
                now
        );
    }

    public ArticleArtefact withManualDueDate(LocalDate newDueDate, Instant now) {
        return new ArticleArtefact(
                this.id,
                this.articleId,
                this.artefactTypeId,
                this.status,
                newDueDate,
                true,
                this.completedAt,
                this.externalUrl,
                this.notes,
                this.createdAt,
                now
        );
    }

    public ArticleArtefact withDateLocked(boolean locked, Instant now) {
        return new ArticleArtefact(
                this.id,
                this.articleId,
                this.artefactTypeId,
                this.status,
                this.dueDate,
                locked,
                this.completedAt,
                this.externalUrl,
                this.notes,
                this.createdAt,
                now
        );
    }

    public ArticleArtefact withUpdatedFields(
            ArtefactStatus newStatus,
            LocalDate newDueDate,
            boolean newDateLocked,
            String newExternalUrl,
            String newNotes,
            Instant now
    ) {
        ArticleArtefact statusUpdated = (newStatus != null) ? withStatus(newStatus, now) : this;
        return new ArticleArtefact(
                statusUpdated.id,
                statusUpdated.articleId,
                statusUpdated.artefactTypeId,
                statusUpdated.status,
                newDueDate,
                newDateLocked,
                statusUpdated.completedAt,
                newExternalUrl,
                newNotes,
                statusUpdated.createdAt,
                now
        );
    }
}
