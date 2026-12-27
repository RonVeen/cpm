package com.ronveen.pipeline.web.viewmodel;

import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.artefact.ArtefactWithType;
import com.ronveen.pipeline.article.Article;
import com.ronveen.pipeline.category.Category;
import com.ronveen.pipeline.health.PipelineWarning;

import java.time.LocalDate;
import java.util.List;

public record ArticleDetailView(
        Article article,
        List<Category> articleCategories,
        List<Category> allCategories,
        List<ArtefactWithType> artefacts,
        List<ArtefactType> availableToAdd,
        List<PipelineWarning> warnings,
        LocalDate today
) {
}
