-- 1. Backfill any existing custom artefact_types that have a NULL code
UPDATE artefact_types
SET code = CASE
    WHEN REGEXP_REPLACE(name, '[^A-Za-z0-9]', '', 'g') <> ''
        THEN LEFT(UPPER(REGEXP_REPLACE(name, '[^A-Za-z0-9]', '', 'g')), 50)
    ELSE 'CUSTOM' || id
END
WHERE code IS NULL;

-- 2. Mapping table defining required/default artefact types per Content Type (ArticleType)
CREATE TABLE content_type_artefacts (
    article_type     VARCHAR(50) NOT NULL
        CHECK (article_type IN (
            'ARTICLE', 'CONFERENCE_TALK', 'MAGAZINE', 'SOCIAL',
            'PRESENTATION', 'VIDEO', 'WEBSITE', 'SERIES'
        )),
    artefact_type_id BIGINT      NOT NULL REFERENCES artefact_types(id) ON DELETE CASCADE,
    PRIMARY KEY (article_type, artefact_type_id)
);

CREATE INDEX idx_content_type_artefacts_artefact_type
    ON content_type_artefacts (artefact_type_id);

-- 3. Seed default deliverables per Content Type
INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'ARTICLE', id FROM artefact_types WHERE code IN ('BLOG', 'LINKEDIN', 'MEDIUM', 'SUBSTACK');

INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'SERIES', id FROM artefact_types WHERE code IN ('BLOG', 'LINKEDIN', 'MEDIUM', 'SUBSTACK');

INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'VIDEO', id FROM artefact_types WHERE code IN ('YOUTUBE', 'IMAGES', 'LINKEDIN');

INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'SOCIAL', id FROM artefact_types WHERE code = 'LINKEDIN';

INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'CONFERENCE_TALK', id FROM artefact_types WHERE code = 'LINKEDIN';

INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'PRESENTATION', id FROM artefact_types WHERE code = 'LINKEDIN';

INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'MAGAZINE', id FROM artefact_types WHERE code = 'LINKEDIN';

INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'WEBSITE', id FROM artefact_types WHERE code = 'LINKEDIN';
