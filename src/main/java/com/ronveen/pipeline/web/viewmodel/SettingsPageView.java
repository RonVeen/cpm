package com.ronveen.pipeline.web.viewmodel;

import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.category.Category;

import java.util.List;
import java.util.Map;
import java.util.Set;

public record SettingsPageView(
        List<Category> categories,
        List<ArtefactType> artefactTypes,
        Map<ArticleType, Set<Long>> contentTypeArtefacts
) {
    public List<ArtefactType> activeArtefactTypes() {
        return artefactTypes.stream()
                .filter(ArtefactType::active)
                .toList();
    }
}
