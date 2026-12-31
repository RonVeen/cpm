package com.ronveen.pipeline.web.viewmodel;

import com.ronveen.pipeline.artefact.ArtefactType;
import com.ronveen.pipeline.article.ArticleStatus;
import com.ronveen.pipeline.article.ArticleType;
import com.ronveen.pipeline.category.Category;

import java.time.LocalDate;
import java.util.List;

public record MatrixPageView(
        List<ArtefactType> columns,
        List<MatrixRowView> rows,
        List<Category> allCategories,
        String query,
        ArticleStatus selectedStatus,
        ArticleType selectedType,
        Long selectedCategoryId,
        boolean showArchived,
        LocalDate today
) {
    public boolean hasActiveFilters() {
        return (query != null && !query.isBlank())
                || selectedStatus != null
                || selectedType != null
                || selectedCategoryId != null
                || showArchived;
    }
}
