package com.ronveen.pipeline.article;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Repository
public class ContentTypeArtefactRepository {

    private final JdbcClient jdbcClient;

    public ContentTypeArtefactRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Transactional(readOnly = true)
    public Set<Long> findActiveArtefactTypeIds(ArticleType articleType) {
        Objects.requireNonNull(articleType, "articleType must not be null");
        List<Long> ids = jdbcClient.sql("""
                        SELECT cta.artefact_type_id
                        FROM content_type_artefacts cta
                        JOIN artefact_types at ON at.id = cta.artefact_type_id
                        WHERE cta.article_type = :articleType
                          AND at.active = TRUE
                        ORDER BY at.sort_order ASC, at.name ASC
                        """)
                .param("articleType", articleType.name())
                .query(Long.class)
                .list();
        return new LinkedHashSet<>(ids);
    }

    @Transactional(readOnly = true)
    public Map<ArticleType, Set<Long>> findAllMappings() {
        Map<ArticleType, Set<Long>> mappings = new EnumMap<>(ArticleType.class);
        for (ArticleType type : ArticleType.values()) {
            mappings.put(type, new LinkedHashSet<>());
        }

        jdbcClient.sql("""
                        SELECT cta.article_type, cta.artefact_type_id
                        FROM content_type_artefacts cta
                        JOIN artefact_types at ON at.id = cta.artefact_type_id
                        ORDER BY at.sort_order ASC, at.name ASC
                        """)
                .query((rs, rowNum) -> {
                    ArticleType articleType = ArticleType.valueOf(rs.getString("article_type"));
                    Long artefactTypeId = rs.getLong("artefact_type_id");
                    mappings.get(articleType).add(artefactTypeId);
                    return null;
                })
                .list();

        return mappings;
    }

    @Transactional
    public void replaceArtefactTypes(ArticleType articleType, Collection<Long> artefactTypeIds) {
        Objects.requireNonNull(articleType, "articleType must not be null");
        jdbcClient.sql("DELETE FROM content_type_artefacts WHERE article_type = :articleType")
                .param("articleType", articleType.name())
                .update();

        if (artefactTypeIds == null || artefactTypeIds.isEmpty()) {
            return;
        }

        Set<Long> deduplicated = new LinkedHashSet<>();
        for (Long id : artefactTypeIds) {
            if (id != null) {
                deduplicated.add(id);
            }
        }

        for (Long artefactTypeId : deduplicated) {
            jdbcClient.sql("""
                            INSERT INTO content_type_artefacts (article_type, artefact_type_id)
                            VALUES (:articleType, :artefactTypeId)
                            """)
                    .param("articleType", articleType.name())
                    .param("artefactTypeId", artefactTypeId)
                    .update();
        }
    }
}
