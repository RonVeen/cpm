package com.ronveen.pipeline.web.viewmodel;

import com.ronveen.pipeline.artefact.ArtefactStatus;
import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArticleArtefact;
import com.ronveen.pipeline.article.Article;

public record CalendarDeliverableItemView(
        ArticleArtefact artefact,
        ArtefactType artefactType,
        Article article,
        boolean overdue
) {
    public boolean isDone() {
        return artefact.status() == ArtefactStatus.DONE;
    }
}
