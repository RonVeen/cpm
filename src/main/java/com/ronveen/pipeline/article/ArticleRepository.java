package com.ronveen.pipeline.article;

import org.springframework.data.repository.ListCrudRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ArticleRepository extends ListCrudRepository<Article, UUID> {

    List<Article> findByArchivedFalseOrderByTargetPublishDateAscCreatedAtDesc();

    List<Article> findAllByOrderByTargetPublishDateAscCreatedAtDesc();

    Optional<Article> findByReferenceKeyIgnoreCase(String referenceKey);
}
