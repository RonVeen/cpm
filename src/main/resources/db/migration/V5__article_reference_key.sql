-- Per-prefix atomic sequence counters for immutable short article reference keys (e.g. ART-0001, BLOG-0001, VID-0001)
CREATE TABLE content_key_sequences (
    prefix     VARCHAR(10) PRIMARY KEY,
    last_value BIGINT      NOT NULL
);

ALTER TABLE articles
    ADD COLUMN reference_key VARCHAR(30);

-- Backfill existing articles ordered by created_at ASC, id ASC
WITH numbered AS (
    SELECT
        id,
        CASE type
            WHEN 'ARTICLE'         THEN 'ART'
            WHEN 'BLOG'            THEN 'BLOG'
            WHEN 'CONFERENCE_TALK' THEN 'TALK'
            WHEN 'MAGAZINE'        THEN 'MAG'
            WHEN 'SOCIAL'          THEN 'SOC'
            WHEN 'PRESENTATION'    THEN 'PRES'
            WHEN 'VIDEO'           THEN 'VID'
            WHEN 'WEBSITE'         THEN 'WEB'
            WHEN 'SERIES'          THEN 'SER'
            ELSE 'ITEM'
        END AS prefix,
        ROW_NUMBER() OVER (
            PARTITION BY type
            ORDER BY created_at ASC, id ASC
        ) AS seq_num
    FROM articles
    WHERE reference_key IS NULL
)
UPDATE articles a
SET reference_key = n.prefix || '-' || CASE
        WHEN n.seq_num < 10000 THEN LPAD(n.seq_num::TEXT, 4, '0')
        ELSE n.seq_num::TEXT
    END
FROM numbered n
WHERE a.id = n.id;

-- Seed content_key_sequences with the highest backfilled value per prefix
INSERT INTO content_key_sequences (prefix, last_value)
SELECT
    SPLIT_PART(reference_key, '-', 1) AS prefix,
    MAX(SPLIT_PART(reference_key, '-', 2)::BIGINT) AS last_value
FROM articles
WHERE reference_key IS NOT NULL
GROUP BY SPLIT_PART(reference_key, '-', 1)
ON CONFLICT (prefix) DO UPDATE
SET last_value = GREATEST(content_key_sequences.last_value, EXCLUDED.last_value);

ALTER TABLE articles
    ALTER COLUMN reference_key SET NOT NULL;

ALTER TABLE articles
    ADD CONSTRAINT uq_articles_reference_key UNIQUE (reference_key);

CREATE UNIQUE INDEX idx_articles_reference_key_upper
    ON articles (UPPER(reference_key));
