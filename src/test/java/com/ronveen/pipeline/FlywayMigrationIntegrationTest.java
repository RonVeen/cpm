package com.ronveen.pipeline;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlywayMigrationIntegrationTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void flywayAppliesInitialSchemaAndSeedData() {
        List<String> tables = jdbcTemplate.queryForList(
                """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = 'public'
                """,
                String.class
        );
        assertThat(tables).contains(
                "categories",
                "artefact_types",
                "articles",
                "article_categories",
                "article_artefacts",
                "content_type_artefacts",
                "content_key_sequences",
                "spring_session",
                "spring_session_attributes",
                "flyway_schema_history"
        );

        List<String> categories = jdbcTemplate.queryForList(
                "SELECT name FROM categories ORDER BY id",
                String.class
        );
        assertThat(categories).containsExactly(
                "AI", "Claude", "Jakarta EE", "Java", "Langchain4J", "Spring AI", "N/A"
        );

        List<Map<String, Object>> artefactTypes = jdbcTemplate.queryForList(
                "SELECT code, name, default_offset_days, sort_order, active FROM artefact_types ORDER BY sort_order"
        );
        assertThat(artefactTypes).hasSize(6);
        assertThat(artefactTypes)
                .extracting(row -> row.get("code"))
                .containsExactly("IMAGES", "YOUTUBE", "BLOG", "LINKEDIN", "MEDIUM", "SUBSTACK");
        assertThat(artefactTypes)
                .extracting(row -> row.get("default_offset_days"))
                .containsExactly(-3, -1, 0, 0, 1, 1);

        List<String> indexes = jdbcTemplate.queryForList(
                "SELECT indexname FROM pg_indexes WHERE schemaname = 'public'",
                String.class
        );
        assertThat(indexes).contains(
                "idx_articles_active_target_date",
                "idx_article_artefacts_due_open",
                "idx_article_categories_category",
                "idx_content_type_artefacts_artefact_type",
                "idx_articles_reference_key_upper"
        );

        String referenceKeyNullable = jdbcTemplate.queryForObject(
                """
                SELECT is_nullable
                FROM information_schema.columns
                WHERE table_schema = 'public'
                  AND table_name = 'articles'
                  AND column_name = 'reference_key'
                """,
                String.class
        );
        assertThat(referenceKeyNullable).isEqualTo("NO");

        List<String> articleDefaults = jdbcTemplate.queryForList(
                """
                SELECT at.code
                FROM content_type_artefacts cta
                JOIN artefact_types at ON at.id = cta.artefact_type_id
                WHERE cta.article_type = 'ARTICLE'
                ORDER BY at.sort_order
                """,
                String.class
        );
        assertThat(articleDefaults).containsExactly("BLOG", "LINKEDIN", "MEDIUM", "SUBSTACK");

        List<String> blogDefaults = jdbcTemplate.queryForList(
                """
                SELECT at.code
                FROM content_type_artefacts cta
                JOIN artefact_types at ON at.id = cta.artefact_type_id
                WHERE cta.article_type = 'BLOG'
                ORDER BY at.sort_order
                """,
                String.class
        );
        assertThat(blogDefaults).containsExactly("BLOG", "LINKEDIN", "MEDIUM", "SUBSTACK");
    }
}
