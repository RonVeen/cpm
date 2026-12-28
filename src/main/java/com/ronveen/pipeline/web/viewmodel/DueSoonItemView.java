package com.ronveen.pipeline.web.viewmodel;

import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.health.PipelineWarning;

import java.time.LocalDate;
import java.util.List;

public record DueSoonItemView(
        ArticleArtefact artefact,
        ArtefactType artefactType,
        Article article,
        List<PipelineWarning> warnings,
        LocalDate today
) {
    public boolean isOverdue() {
        return artefact.status() != ArtefactStatus.DONE
                && artefact.dueDate() != null
                && artefact.dueDate().isBefore(today);
    }

    public boolean isDueToday() {
        return artefact.status() != ArtefactStatus.DONE
                && artefact.dueDate() != null
                && artefact.dueDate().isEqual(today);
    }
}
