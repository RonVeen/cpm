# Content Publishing Pipeline — Technical Specification (`SPEC.md`)

## 1. Project Overview
Build a single-user, cloud-hosted web application (wrapped as a Progressive Web App for macOS, iOS, and desktop browsers) to plan, schedule, and track content creation and multi-channel distribution for **ronveen.com**.

The application replaces Notion by modeling content items (`articles`) and their deliverables (`article_artefacts`) as a structured workflow with:
* Automatic artefact scaffolding and backward scheduling relative to a target publish date (`T+0`).
* Dynamic, database-backed `categories` and `artefact_types`.
* A pure, non-blocking **Soft-Warning Engine** that flags SEO buffer violations (e.g., Medium/Substack scheduled less than 1 day after the blog), missing canonical posts, upstream blockers, and overdue items.
* Two primary views: a **Desktop Matrix View** for editorial overview and a **Mobile "Due Soon" Action View** for quick status updates on iOS.

---

## 2. Tech Stack & Constraints
* **Language:** **Java 25** (LTS — use records, sealed types, switch expressions, `java.time`, and virtual threads enabled via `spring.threads.virtual.enabled=true`).
* **Framework:** **Spring Boot 4.x** (latest stable 4.x release) with Maven.
* **Data Access:** Spring Data JDBC + Flyway + PostgreSQL 16+. (Avoid JPA/Hibernate overhead; keep SQL and aggregates explicit.)
* **Frontend:** JTE (`gg.jte:jte-spring-boot-starter-3` or the latest Spring Boot 4-compatible JTE starter) + HTMX 2.x + Tailwind CSS (via CDN for MVP or standalone CLI build).
* **PWA:** Standard `manifest.json`, iOS Apple Web App meta tags, and a lightweight Service Worker for installability on macOS Safari ("Add to Dock") and iOS Safari ("Add to Home Screen").
* **Security:** Spring Security OAuth2 Client (GitHub login) restricted to a single allowed GitHub user ID, with a 30-day `HttpOnly` session cookie. Include a `local` Spring profile that bypasses OAuth2 for frictionless local development.
* **Testing:** JUnit 5, AssertJ, Spring Boot Test, and Testcontainers (PostgreSQL).
* **Base Package:** `com.ronveen.pipeline` .

---

## 3. Package Structure
Organize by domain feature rather than technical layers:

```text
src/main/java/com/ronveen/pipeline/
├── PipelineApplication.java
├── config/
│   ├── SecurityConfig.java          # GitHub OAuth2 single-user gate + HTMX CSRF
│   └── LocalSecurityConfig.java     # @Profile("local") permit-all / mock user
├── category/
│   ├── Category.java
│   ├── CategoryRepository.java
│   └── CategoryService.java
├── artefact/
│   ├── ArtefactType.java
│   ├── ArtefactTypeRepository.java
│   ├── ArticleArtefact.java
│   ├── ArtefactStatus.java
│   └── ArtefactRepository.java
├── article/
│   ├── Article.java
│   ├── ArticleType.java
│   ├── ArticleStatus.java
│   ├── ArticleRepository.java
│   ├── ArticleService.java          # Scaffolding, cascading date shifts, CRUD
│   └── ArticleTemplates.java        # Default artefact codes per ArticleType
├── health/
│   ├── PipelineHealthEvaluator.java # Pure domain service (no DB dependencies)
│   ├── PipelineWarning.java
│   ├── WarningSeverity.java
│   └── WarningCode.java
└── web/
    ├── MatrixController.java        # Desktop Matrix + HTMX row/pill endpoints
    ├── DueSoonController.java       # Mobile Action View
    ├── ArticleController.java       # Create/Edit/Archive/Delete articles
    ├── SettingsController.java      # Manage categories & artefact types
    └── viewmodel/                   # Read-only records passed to JTE templates

src/main/jte/
├── layout/
│   └── main.jte                     # HTML shell, Tailwind, HTMX, PWA meta tags, nav
├── matrix/
│   ├── index.jte                    # Full Matrix page
│   └── _row.jte                     # HTMX partial for a single article row
├── duesoon/
│   ├── index.jte                    # Mobile-first Due Soon list
│   └── _item.jte                    # HTMX partial for a single artefact card
├── article/
│   ├── form.jte                     # New / Edit article form
│   └── detail.jte                   # Single article detail + artefacts + warnings
└── settings/
    └── index.jte                    # CRUD tables for Categories & Artefact Types

src/main/resources/
├── application.yml
├── db/migration/
│   └── V1__init_schema.sql
└── static/
    ├── manifest.json
    ├── sw.js
    └── icons/                       # 192x192 and 512x512 placeholder PNG icons
```

---

## 4. Database Schema (`V1__init_schema.sql`)
Implement this exact PostgreSQL schema via Flyway:

```sql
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
```

---

## 5. Domain Model & Business Logic

### 5.1 Enums
* **`ArticleStatus`**: `IDEA`, `DRAFT`, `REVIEW`, `PUBLISHED`
* **`ArticleType`**: `ARTICLE`, `CONFERENCE_TALK`, `MAGAZINE`, `SOCIAL`, `PRESENTATION`, `VIDEO`, `WEBSITE`, `SERIES`
* **`ArtefactStatus`**: `NOT_STARTED`, `IN_PROGRESS`, `REVIEW`, `DONE`
  * Provide a `next()` method for single-click status cycling in the UI: `NOT_STARTED` -> `IN_PROGRESS` -> `REVIEW` -> `DONE` -> `NOT_STARTED`.
  * When transitioning *into* `DONE`, set `completed_at = Instant.now()`. When transitioning *out* of `DONE`, set `completed_at = null`.
* **`WarningSeverity`**: `HIGH`, `MEDIUM`, `LOW`
* **`WarningCode`**: `SEO_BUFFER_VIOLATION`, `CANONICAL_NOT_LIVE`, `UPSTREAM_BLOCKER`, `OVERDUE`, `STATUS_MISMATCH`

### 5.2 Scaffolding & Backward Scheduling (`ArticleService`)
* When creating a new article, the UI pre-selects default `artefact_types` based on `ArticleType` (user can freely check/uncheck before saving):
  * `ARTICLE`, `SERIES`: `BLOG`, `LINKEDIN`, `MEDIUM`, `SUBSTACK` (with `IMAGES`, `YOUTUBE` unchecked by default).
  * `VIDEO`: `YOUTUBE`, `IMAGES`, `LINKEDIN`.
  * `SOCIAL`: `LINKEDIN`.
  * `CONFERENCE_TALK`, `PRESENTATION`, `MAGAZINE`, `WEBSITE`: `LINKEDIN` (user checks any others).
* For every selected `ArtefactType`, create an `article_artefacts` row:
  * If `article.targetPublishDate != null`, set `due_date = article.targetPublishDate.plusDays(artefactType.defaultOffsetDays())`.
  * Otherwise, `due_date = null`.

### 5.3 Cascading Date Rescheduling
* When `article.targetPublishDate` is updated on an existing article:
  * For every child `article_artefacts` row where `status != DONE` and `date_locked == false`:
    * Recalculate `due_date = newTargetPublishDate.plusDays(artefactType.defaultOffsetDays())`.
* When a user manually edits an individual artefact's `due_date`, automatically set `date_locked = true` (with an option in the UI to unlock it).

### 5.4 Soft-Warning Engine (`PipelineHealthEvaluator`)
Pure, stateless domain service. **Warnings are never persisted to the database**; they are computed dynamically per article and returned in view models. **Warnings never block saves or status transitions.**

Signature:
```java
public List<PipelineWarning> evaluate(
    Article article,
    List<ArtefactWithType> artefacts,
    LocalDate today
)
```

Implement these five rules:

1. **`SEO_BUFFER_VIOLATION` (`HIGH`):**
   * Applies if an artefact with code `BLOG` exists alongside `MEDIUM` and/or `SUBSTACK`.
   * Triggers for `MEDIUM` or `SUBSTACK` if:
     * Both have non-null `due_date` and `syndication.dueDate.isBefore(blog.dueDate.plusDays(1))`, **OR**
     * Both have non-null `completed_at` and `syndication.completedAt.isBefore(blog.completedAt.plus(Duration.ofHours(24)))`.
   * Message example: `"Medium is scheduled less than 1 day after Blog (SEO duplicate content risk)."`

2. **`CANONICAL_NOT_LIVE` (`MEDIUM`):**
   * Applies if `BLOG` exists and any of `MEDIUM`, `SUBSTACK`, or `LINKEDIN` has status `REVIEW` or `DONE`.
   * Triggers if `article.status != PUBLISHED` OR `blog.status != DONE`.
   * Message example: `"Substack is marked DONE, but the canonical Blog post is not live yet."`

3. **`UPSTREAM_BLOCKER` (`MEDIUM`):**
   * Applies if `article.targetPublishDate != null` and `IMAGES` or `YOUTUBE` exists with status `NOT_STARTED` or `IN_PROGRESS`.
   * Triggers if `!today.isBefore(article.targetPublishDate.minusDays(1))` (within 24 hours of publish date or past it).
   * Message example: `"Images is still Not Started with target publish date tomorrow."`

4. **`OVERDUE` (`HIGH`):**
   * Applies to any artefact where `status != DONE` and `due_date != null` and `due_date.isBefore(today)`.
   * Message example: `"YouTube is overdue (due 2026-12-14)."`

5. **`STATUS_MISMATCH` (`LOW`):**
   * Triggers if `article.status == PUBLISHED` and at least one artefact has `status != DONE`.
   * Also triggers if `!artefacts.isEmpty()`, all artefacts have `status == DONE`, and `article.status` is `IDEA`, `DRAFT`, or `REVIEW`.

---

## 6. HTTP Endpoints & HTMX Contract

| Method | Path | Behavior / Response |
| :--- | :--- | :--- |
| `GET` | `/` | Redirects to `/matrix` (or `/due-soon` on mobile if preferred, with top nav toggle). |
| `GET` | `/matrix` | Renders Desktop Matrix View. Supports query filters: `status`, `type`, `categoryId`, `showArchived=false`. |
| `GET` | `/due-soon` | Renders Mobile Action View: open artefacts (`status != DONE`) sorted by `due_date ASC NULLS LAST`, grouped into **Overdue**, **Due Today**, **Next 7 Days**, and **Later / Unscheduled**. |
| `GET` | `/articles/new` | Renders New Article form with all active categories and artefact types. |
| `POST` | `/articles` | Creates article, links categories, scaffolds selected artefacts with calculated due dates. Redirects to `/matrix`. |
| `GET` | `/articles/{id}` | Renders Article Detail & Edit page (full notes, canonical URL, individual artefact dates/URLs/locks, warning list). |
| `PUT` / `POST` | `/articles/{id}` | Updates article metadata, categories, and cascades `target_publish_date` changes to unlocked open artefacts. |
| `POST` | `/articles/{id}/archive` | Toggles `archived` flag. |
| `PATCH` | `/artefacts/{id}/cycle-status` | **HTMX endpoint.** Cycles artefact status (`NOT_STARTED` -> `IN_PROGRESS` -> `REVIEW` -> `DONE`), updates `completed_at`, re-evaluates warnings, and returns `matrix/_row.jte` (when `hx-target` is a matrix row) or `duesoon/_item.jte` (when called from Due Soon view). |
| `PATCH` | `/artefacts/{id}` | **HTMX endpoint.** Updates artefact `status`, `due_date` (sets `date_locked = true`), `date_locked`, `external_url`, or `notes`. Returns refreshed partial. |
| `POST` | `/articles/{articleId}/artefacts/{artefactTypeId}` | **HTMX endpoint.** Adds a missing artefact to an existing article (e.g., clicking `+` in an empty Matrix cell). Returns updated `matrix/_row.jte`. |
| `DELETE` | `/artefacts/{id}` | **HTMX endpoint.** Removes an artefact from an article. Returns updated `matrix/_row.jte`. |
| `GET` | `/settings` | Renders Categories & Artefact Types management page. |
| `POST` | `/settings/categories` | Adds a new category (`name`, `color_hex`). |
| `DELETE` | `/settings/categories/{id}` | Deletes category if unused; otherwise returns friendly flash error. |
| `POST` | `/settings/artefact-types` | Adds a new custom artefact type (`code = NULL`, `name`, `default_offset_days`, `sort_order`). |
| `PATCH` | `/settings/artefact-types/{id}` | Updates `name`, `default_offset_days`, `sort_order`, or `active` flag. |

---

## 7. UI/UX & PWA Specifications

### 7.1 Visual Design & Status Colors
* Clean, high-contrast utility UI using Tailwind CSS (light/dark or crisp slate palette).
* **Artefact Status Pills:**
  * `NOT_STARTED`: Slate/Gray
  * `IN_PROGRESS`: Blue
  * `REVIEW`: Amber
  * `DONE`: Emerald/Green
* **Warning Indicators:**
  * `HIGH`: Red badge/icon with tooltip/popover listing exact warning messages.
  * `MEDIUM`: Amber badge/icon.
  * `LOW`: Subtle slate/blue info indicator.
* **Desktop Matrix View (`/matrix`):**
  * Sticky left column: Article Title (links to `/articles/{id}`), Type badge, Category color pills, Article Status, Target Publish Date, and Warning count badge.
  * Dynamic columns: All `artefact_types` where `active = true`, ordered by `sort_order`.
  * Each cell shows either:
    * A clickable status pill + compact due date (`Dec 18`) + lock icon if `date_locked`, OR
    * A subtle `+` button to attach that artefact type to the article on the fly.
  * Clicking a status pill triggers `hx-patch="/artefacts/{id}/cycle-status"` and swaps the entire `<tr>` (`hx-swap="outerHTML"`), immediately updating both the cell and the row's warning badge.
* **Mobile "Due Soon" View (`/due-soon`):**
  * Touch-friendly cards (minimum 44px tap targets) showing Artefact Type, Parent Article Title, Due Date (highlighted red if overdue), Warning badges, and a single-tap status button.
  * Bottom navigation bar on mobile (`Matrix` | `Due Soon` | `+ New` | `Settings`).

### 7.2 PWA Configuration
* Serve `/manifest.json` with `name`, `short_name` ("Pipeline"), `start_url: "/due-soon"`, `display: "standalone"`, `background_color`, `theme_color`, and icons.
* Include iOS-specific meta tags in `layout/main.jte`:
  * `<meta name="apple-mobile-web-app-capable" content="yes">`
  * `<meta name="apple-mobile-web-app-status-bar-style" content="black-translucent">`
  * `<meta name="viewport" content="width=device-width, initial-scale=1, viewport-fit=cover">`
  * `<link rel="apple-touch-icon" href="/icons/icon-192.png">`
* Register a minimal `/sw.js` (network-first passthrough) so browsers recognize the app as installable without caching stale dynamic HTML.

---

## 8. Security & Environment Configuration

### Required Environment Variables
```properties
SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/pipeline
SPRING_DATASOURCE_USERNAME=pipeline
SPRING_DATASOURCE_PASSWORD=pipeline

# Production OAuth2 (GitHub)
GITHUB_CLIENT_ID=...
GITHUB_CLIENT_SECRET=...
APP_ALLOWED_GITHUB_ID=...          # Single-user gate: numeric GitHub user ID
```

### Security Rules
* **Production profile (default):**
  * Require authentication on all routes except `/manifest.json`, `/sw.js`, `/icons/**`, `/login`, and `/actuator/health`.
  * Custom `OAuth2UserService` checks `String.valueOf(user.getAttributes().get("id")).equals(allowedGithubId)`. Reject any other GitHub user with HTTP 403 (`AccessDeniedException`).
  * Configure session cookie with `httpOnly=true`, `secure=true`, `sameSite=Lax`, and 30-day max-age (use Spring Session JDBC or persistent remember-me so restarts don't log out iOS/macOS PWAs).
  * Set `server.forward-headers-strategy=framework` so HTTPS redirects and OAuth2 callback URLs work cleanly behind cloud reverse proxies (Fly.io / Railway).
  * Wire Spring Security CSRF token into `layout/main.jte` via `<meta>` and `hx-headers` on `<body>` so all HTMX `POST`/`PATCH`/`DELETE` calls pass CSRF cleanly.
* **`local` profile (`--spring.profiles.active=local`):**
  * Permit all requests without GitHub credentials so the app can be run and tested immediately on localhost.

---

## 9. Cloud Deployment Instructions

Generate the following deployment artifacts in the repository root: `Dockerfile`, `compose.yaml` (local dev PostgreSQL), and `fly.toml` (for Fly.io deployment).

### 9.1 Containerization (`Dockerfile`)
Use a multi-stage Docker build targeting **Java 25** with JTE precompilation enabled in the Maven build so templates are compiled into `.class` files before packaging:
* **Build stage:** `maven:3.9-eclipse-temurin-25-alpine` (runs `mvn -B -DskipTests package`).
* **Runtime stage:** `eclipse-temurin:25-jre-alpine` (non-root user, exposes port `8080`, JVM flags `-XX:MaxRAMPercentage=75.0 -XX:+UseZGC`).
* Include a `HEALTHCHECK` hitting `http://localhost:8080/actuator/health`.

### 9.2 Cloud Database Setup (Neon Serverless PostgreSQL)
1. Create a free-tier project on **Neon** (https://neon.tech) in an EU region (e.g., `eu-central-1` / Frankfurt for low latency from the Netherlands).
2. Create a database named `pipeline`.
3. Copy the pooled connection details and format them as a JDBC URL with SSL enforced:
   ```text
   jdbc:postgresql://<neon-host>/pipeline?sslmode=require
   ```
4. **Migrations:** Flyway runs automatically on application startup (`spring.flyway.enabled=true`) and creates all tables and seed data on first boot. No manual SQL execution is required.

### 9.3 GitHub OAuth App Setup
1. In GitHub → **Settings → Developer settings → OAuth Apps → New OAuth App**:
   * **Homepage URL:** `https://pipeline.ronveen.com` (or your Fly.io URL `https://<app-name>.fly.dev`)
   * **Authorization callback URL:** `https://pipeline.ronveen.com/login/oauth2/code/github`
2. Note the **Client ID** and generate a **Client Secret**.
3. Retrieve your numeric GitHub user ID via `https://api.github.com/users/<your-github-username>` (the `"id"` field).

### 9.4 Cloud Application Hosting (Fly.io — Recommended)
Deploy the Spring Boot container to **Fly.io** in the Amsterdam (`ams`) region for minimal latency and automatic TLS:

1. **Install & login:**
   ```bash
   brew install flyctl
   fly auth login
   ```
2. **Initialize the app (using the generated `fly.toml`):**
   * Configure `primary_region = "ams"`, `internal_port = 8080`, `force_https = true`, `auto_stop_machines = "stop"`, `auto_start_machines = true`, `min_machines_running = 0` (scales to zero when idle; wakes in ~1–2s on request), and `512MB` RAM.
   * Create the app:
     ```bash
     fly apps create ronveen-pipeline
     ```
3. **Set encrypted secrets (never commit these):**
   ```bash
   fly secrets set \
     SPRING_DATASOURCE_URL="jdbc:postgresql://<neon-host>/pipeline?sslmode=require" \
     SPRING_DATASOURCE_USERNAME="<neon-user>" \
     SPRING_DATASOURCE_PASSWORD="<neon-password>" \
     GITHUB_CLIENT_ID="<github-client-id>" \
     GITHUB_CLIENT_SECRET="<github-client-secret>" \
     APP_ALLOWED_GITHUB_ID="<your-numeric-github-id>"
   ```
4. **Deploy:**
   ```bash
   fly deploy
   ```
5. **Custom Domain (Optional — `pipeline.ronveen.com`):**
   ```bash
   fly certs create pipeline.ronveen.com
   ```
   Add the `CNAME` (or `A`/`AAAA`) record shown by `fly certs show pipeline.ronveen.com` to your DNS provider for `ronveen.com`. Fly.io automatically provisions and renews Let's Encrypt TLS certificates.

*(Alternative: **Railway** — connect the GitHub repo, point it to the `Dockerfile`, add the exact same 6 environment variables, and attach a custom domain in the Railway dashboard.)*

### 9.5 Installing the PWA on macOS & iOS
* **macOS:** Open `https://pipeline.ronveen.com` in Safari → **File → Add to Dock…**
* **iOS:** Open `https://pipeline.ronveen.com` in Safari → **Share → Add to Home Screen**.

---

## 10. Testing Strategy & Acceptance Criteria
1. **Unit Tests (`PipelineHealthEvaluatorTest`):**
   * Exhaustively test all 5 warning rules:
     * `MEDIUM`/`SUBSTACK` scheduled on `T+0` (same day as `BLOG`) triggers `SEO_BUFFER_VIOLATION`.
     * `MEDIUM`/`SUBSTACK` scheduled on `T+1` does **not** trigger `SEO_BUFFER_VIOLATION`.
     * `MEDIUM` completed 12 hours after `BLOG` triggers `SEO_BUFFER_VIOLATION`; 25 hours after does not.
     * `CANONICAL_NOT_LIVE` triggers when `LINKEDIN` is `DONE` while `BLOG` is `REVIEW`.
     * `UPSTREAM_BLOCKER` triggers for `IMAGES`/`YOUTUBE` at `T-1` when `NOT_STARTED`, clears when `REVIEW` or `DONE`.
     * `OVERDUE` triggers when `due_date < today` and status != `DONE`.
     * `STATUS_MISMATCH` triggers in both directions.
     * Custom artefact types (`code = null`) still trigger `OVERDUE` and `STATUS_MISMATCH` without NPEs.
2. **Integration Tests (`ArticleServiceIntegrationTest` with Testcontainers PostgreSQL):**
   * Creating an article scaffolds the selected artefacts with accurate `T + default_offset_days` due dates and links multiple categories.
   * Shifting `target_publish_date` updates open unlocked artefacts, skips `DONE` artefacts, and skips `date_locked = true` artefacts.
   * Deleting a category that is still referenced by an article fails cleanly (referential integrity).
3. **Web/HTMX Tests (`MatrixControllerTest`):**
   * `PATCH /artefacts/{id}/cycle-status` updates DB state and returns HTTP 200 with the rendered `<tr>` fragment containing the updated status pill and recalculated warnings.

---

## 11. Recommended Implementation Order
Execute in these milestones, verifying `mvn test` after each:

1. **Milestone 1 — Project Bootstrap & Database:** Create `pom.xml` (Java 25, Spring Boot 4.x), `compose.yaml`, `application.yml`, `V1__init_schema.sql`, and verify Flyway migration runs cleanly against PostgreSQL.
2. **Milestone 2 — Domain & Warning Engine:** Implement entities/records, repositories, `PipelineHealthEvaluator`, and `ArticleService` (scaffolding + cascading dates) along with all unit and Testcontainers integration tests.
3. **Milestone 3 — JTE + HTMX UI:** Build `layout/main.jte`, Desktop Matrix View (`/matrix` + `_row.jte`), Mobile Due Soon View (`/due-soon` + `_item.jte`), Article create/edit forms, and Settings CRUD.
4. **Milestone 4 — Auth, PWA & Cloud Packaging:** Add `SecurityConfig` (GitHub OAuth2 single-user gate + `local` profile), `manifest.json`, `sw.js`, icons, multi-stage Java 25 `Dockerfile`, and `fly.toml`.