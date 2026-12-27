package com.ronveen.pipeline.artefact;

import org.springframework.data.jdbc.repository.query.Query;
import org.springframework.data.repository.ListCrudRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ArtefactRepository extends ListCrudRepository<ArticleArtefact, UUID> {

    List<ArticleArtefact> findByArticleId(UUID articleId);

    List<ArticleArtefact> findByArticleIdIn(Collection<UUID> articleIds);

    Optional<ArticleArtefact> findByArticleIdAndArtefactTypeId(UUID articleId, Long artefactTypeId);

    @Query("""
            SELECT aa.*
            FROM article_artefacts aa
            JOIN articles a ON a.id = aa.article_id
            JOIN artefact_types at ON at.id = aa.artefact_type_id
            WHERE aa.status <> 'DONE'
              AND a.archived = FALSE
              AND at.active = TRUE
            ORDER BY aa.due_date ASC NULLS LAST, aa.created_at ASC
            """)
    List<ArticleArtefact> findAllOpenForActiveArticles();
}
