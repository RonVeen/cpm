package com.ronveen.pipeline.web.viewmodel;

import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.category.Category;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record ArticleFormView(
        List<Category> allCategories,
        List<ArtefactType> activeArtefactTypes,
        ArticleType defaultArticleType,
        Set<Long> defaultArtefactTypeIds,
        Map<String, List<Long>> defaultTypeIdsByArticleType
) {
}
