-- Add BLOG to allowed ArticleType values on articles and content_type_artefacts
ALTER TABLE articles
    DROP CONSTRAINT IF EXISTS articles_type_check;

ALTER TABLE articles
    ADD CONSTRAINT articles_type_check
        CHECK (type IN (
            'ARTICLE', 'BLOG', 'CONFERENCE_TALK', 'MAGAZINE', 'SOCIAL',
            'PRESENTATION', 'VIDEO', 'WEBSITE', 'SERIES'
        ));

ALTER TABLE content_type_artefacts
    DROP CONSTRAINT IF EXISTS content_type_artefacts_article_type_check;

ALTER TABLE content_type_artefacts
    ADD CONSTRAINT content_type_artefacts_article_type_check
        CHECK (article_type IN (
            'ARTICLE', 'BLOG', 'CONFERENCE_TALK', 'MAGAZINE', 'SOCIAL',
            'PRESENTATION', 'VIDEO', 'WEBSITE', 'SERIES'
        ));

INSERT INTO content_type_artefacts (article_type, artefact_type_id)
SELECT 'BLOG', id FROM artefact_types WHERE code IN ('BLOG', 'LINKEDIN', 'MEDIUM', 'SUBSTACK')
ON CONFLICT DO NOTHING;
