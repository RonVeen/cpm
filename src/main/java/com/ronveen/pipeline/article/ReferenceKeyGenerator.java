package com.ronveen.pipeline.article;

import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;

@Component
public class ReferenceKeyGenerator {

    private final JdbcClient jdbcClient;

    public ReferenceKeyGenerator(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Transactional
    public String nextKey(ArticleType articleType) {
        String prefix = Objects.requireNonNull(articleType, "articleType must not be null").keyPrefix();
        Long nextValue = jdbcClient.sql("""
                        INSERT INTO content_key_sequences (prefix, last_value)
                        VALUES (:prefix, 1)
                        ON CONFLICT (prefix)
                        DO UPDATE SET last_value = content_key_sequences.last_value + 1
                        RETURNING last_value
                        """)
                .param("prefix", prefix)
                .query(Long.class)
                .single();
        return "%s-%04d".formatted(prefix, nextValue);
    }
}
