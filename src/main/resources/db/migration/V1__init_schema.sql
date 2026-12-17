-- 1. Categories (extensible via UI)
CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    color_hex   VARCHAR(7)   NOT NULL DEFAULT '#64748B',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

INSERT INTO categories (name, color_hex) VALUES
    ('AI',          '#8B5CF6'),
    ('Claude',      '#D97706'),
    ('Jakarta EE',  '#0EA5E9'),
    ('Java',        '#EA580C'),
    ('Langchain4J', '#10B981'),
    ('Spring AI',   '#16A34A'),
    ('N/A',         '#64748B');

-- 2. Artefact Types (extensible lookup table with scheduling defaults)
CREATE TABLE artefact_types (
    id                  BIGSERIAL PRIMARY KEY,
    code                VARCHAR(50)  UNIQUE, -- Immutable key for built-in warning rules; NULL for custom types
    name                VARCHAR(100) NOT NULL UNIQUE,
    default_offset_days INT          NOT NULL DEFAULT 0,
    sort_order          INT          NOT NULL DEFAULT 100,
    active              BOOLEAN      NOT NULL DEFAULT TRUE
);

INSERT INTO artefact_types (code, name, default_offset_days, sort_order) VALUES
    ('IMAGES',   'Images',   -3, 10),
    ('YOUTUBE',  'YouTube',  -1, 20),
    ('BLOG',     'Blog',      0, 30),
    ('LINKEDIN', 'LinkedIn',  0, 40),
    ('MEDIUM',   'Medium',    1, 50),
    ('SUBSTACK', 'Substack',  1, 60);

-- 3. Articles (main content pipeline items)
CREATE TABLE articles (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    title               VARCHAR(255) NOT NULL,
    slug                VARCHAR(255),
    type                VARCHAR(50)  NOT NULL
        CHECK (type IN (
            'ARTICLE', 'CONFERENCE_TALK', 'MAGAZINE', 'SOCIAL',
            'PRESENTATION', 'VIDEO', 'WEBSITE', 'SERIES'
        )),
    status              VARCHAR(30)  NOT NULL DEFAULT 'IDEA'
        CHECK (status IN ('IDEA', 'DRAFT', 'REVIEW', 'PUBLISHED')),
    target_publish_date DATE,
    canonical_url       VARCHAR(500),
    notes               TEXT,
    archived            BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- 4. Many-to-many join table between Articles and Categories
CREATE TABLE article_categories (
    article_id  UUID   NOT NULL REFERENCES articles(id) ON DELETE CASCADE,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE RESTRICT,
    PRIMARY KEY (article_id, category_id)
);

-- 5. Per-article Artefact instances
CREATE TABLE article_artefacts (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    article_id       UUID        NOT NULL REFERENCES articles(id) ON DELETE CASCADE,
    artefact_type_id BIGINT      NOT NULL REFERENCES artefact_types(id) ON DELETE RESTRICT,
    status           VARCHAR(30) NOT NULL DEFAULT 'NOT_STARTED'
        CHECK (status IN ('NOT_STARTED', 'IN_PROGRESS', 'REVIEW', 'DONE')),
    due_date         DATE,
    date_locked      BOOLEAN     NOT NULL DEFAULT FALSE,
    completed_at     TIMESTAMPTZ,
    external_url     VARCHAR(500),
    notes            TEXT,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (article_id, artefact_type_id)
);

-- Indexes for Matrix and Mobile "Due Soon" views
CREATE INDEX idx_articles_active_target_date
    ON articles (target_publish_date)
    WHERE archived = FALSE;

CREATE INDEX idx_article_artefacts_due_open
    ON article_artefacts (due_date)
    WHERE status <> 'DONE';

CREATE INDEX idx_article_categories_category
    ON article_categories (category_id);
