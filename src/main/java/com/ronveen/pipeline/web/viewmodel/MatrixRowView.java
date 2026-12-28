package com.ronveen.pipeline.web.viewmodel;

import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.category.Category;
import com.ronveen.pipeline.health.PipelineWarning;
import com.ronveen.pipeline.health.WarningSeverity;

import java.util.List;
import java.util.Map;

public record MatrixRowView(
        Article article,
        List<Category> categories,
        Map<Long, ArticleArtefact> artefactsByTypeId,
        List<PipelineWarning> warnings
) {
    public boolean hasWarnings() {
        return warnings != null && !warnings.isEmpty();
    }

    public int warningCount() {
        return (warnings == null) ? 0 : warnings.size();
    }

    public WarningSeverity highestSeverity() {
        if (warnings == null || warnings.isEmpty()) {
            return null;
        }
        return warnings.getFirst().severity();
    }

    public ArticleArtefact artefactFor(Long artefactTypeId) {
        return artefactsByTypeId.get(artefactTypeId);
    }

    public boolean isOverdue(ArticleArtefact artefact, java.time.LocalDate today) {
        return artefact != null
                && artefact.status() != ArtefactStatus.DONE
                && artefact.dueDate() != null
                && artefact.dueDate().isBefore(today);
    }
}
