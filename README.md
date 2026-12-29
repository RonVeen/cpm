# Content Publishing Pipeline

Single-user web application and Progressive Web App (PWA) for planning, scheduling, and tracking multi-channel content publishing for **ronveen.com**.

## Tech Stack

- **Java 25** (virtual threads enabled) & **Spring Boot 4.x** (Maven)
- **Spring Data JDBC** + **Flyway** + **PostgreSQL 16+**
- **JTE** (precompiled in production) + **HTMX 2** + **Tailwind CSS**
- **Spring Security OAuth2 Client** (single-user GitHub login) + **Spring Session JDBC** (30-day persistent sessions)
- **PWA** (`manifest.json`, network-first `sw.js`, iOS/macOS icons)

---

## Local Development

### Prerequisites

- **Java 25**
- **Maven 3.9+**
- **Docker** (Docker Desktop, OrbStack, or Colima)

### 1. Start PostgreSQL

Start the local PostgreSQL 16 container defined in `compose.yaml` (`pipeline` database, user `pipeline`, password `pipeline` on port `5432`):

```sh
docker compose up -d
```

### 2. Run the Application

Run with the `local` Spring profile. This bypasses GitHub OAuth2 (`LocalSecurityConfig`), enables JTE template hot-reload (`application-local.yml`), and automatically executes Flyway migrations (`V1`–`V3`) on startup:

```sh
mvn spring-boot:run -Dspring-boot.run.profiles=local
```

Open the application in your browser:

- **Desktop Matrix:** http://localhost:8080/matrix
- **Mobile "Due Soon":** http://localhost:8080/due-soon
- **New Artefact:** http://localhost:8080/articles/new
- **Settings:** http://localhost:8080/settings
- **Health Check:** http://localhost:8080/actuator/health

### 3. Run Tests

The test suite runs unit tests, Flyway migrations, Spring Data JDBC repository/service tests, security/CSRF checks, and full-stack MockMvc/HTMX tests against PostgreSQL via Testcontainers:

```sh
mvn test
```

### 4. Local Docker Image Build (Optional)

Verify the multi-stage Java 25 production container build (with JTE precompilation) locally before deploying:

```sh
docker build -t ronveen-pipeline .
```

---

## Cloud Architecture & Hosting

| Component | Service | Configuration |
| :--- | :--- | :--- |
| **Application** | **Fly.io** (`fra` — Frankfurt) | Multi-stage Java 25 container (`Dockerfile` + `fly.toml`), `512MB` RAM, forced HTTPS, suspends to snapshot when idle (resumes in <1s). |
| **Database** | **Neon Serverless PostgreSQL** (`eu-central-1` — Frankfurt) | Free-tier pooled PostgreSQL with SSL required (`sslmode=require`). Flyway runs migrations automatically on boot. |
| **Authentication** | **GitHub OAuth App** | Restricted to a single numeric GitHub user ID (`APP_ALLOWED_GITHUB_ID`). Sessions are stored in PostgreSQL (`SPRING_SESSION`) for 30 days so scale-to-zero restarts do not log out PWAs. |

*(Alternative app host: **Railway** — connect the repository, point to `Dockerfile`, and configure the same 6 environment variables below.)*

---

## Cloud Deployment

### 1. Create the Neon PostgreSQL Database

1. Create a free-tier project on [Neon](https://neon.tech) in an EU region (e.g., `eu-central-1` / Frankfurt).
2. Create a database named `pipeline`.
3. Copy the pooled connection details and format the JDBC URL with SSL enforced:
   ```text
   jdbc:postgresql://<neon-host>/pipeline?sslmode=require
   ```
4. No manual SQL execution is needed — Flyway creates all tables, indexes, and seed data automatically on first boot.

### 2. Create a GitHub OAuth App

1. Go to GitHub → **Settings → Developer settings → OAuth Apps → New OAuth App**.
2. Configure:
   - **Homepage URL:** `https://pipeline.ronveen.com` (or `https://ronveen-pipeline.fly.dev`)
   - **Authorization callback URL:** `https://pipeline.ronveen.com/login/oauth2/code/github`
3. Copy the **Client ID** and generate a **Client Secret**.
4. Find your numeric GitHub user ID at `https://api.github.com/users/<your-github-username>` (the `"id"` field).

### 3. Deploy to Fly.io

1. Install `flyctl` and log in:
   ```sh
   brew install flyctl
   fly auth login
   ```
2. Create the Fly.io app (matching `fly.toml`):
   ```sh
   fly apps create ronveen-pipeline
   ```
3. Configure encrypted secrets (never commit these):
   ```sh
   fly secrets set \
     SPRING_DATASOURCE_URL="jdbc:postgresql://<neon-host>/pipeline?sslmode=require" \
     SPRING_DATASOURCE_USERNAME="<neon-user>" \
     SPRING_DATASOURCE_PASSWORD="<neon-password>" \
     GITHUB_CLIENT_ID="<github-client-id>" \
     GITHUB_CLIENT_SECRET="<github-client-secret>" \
     APP_ALLOWED_GITHUB_ID="<your-numeric-github-id>"
   ```
4. Deploy:
   ```sh
   fly deploy
   ```

### 4. Custom Domain (Optional — `pipeline.ronveen.com`)

```sh
fly certs create pipeline.ronveen.com
fly certs show pipeline.ronveen.com
```

Add the `CNAME` (or `A`/`AAAA`) DNS record displayed by `fly certs show` in your DNS provider for `ronveen.com`. Fly.io automatically provisions and renews Let's Encrypt TLS certificates.

---

## Installing as a PWA

- **macOS:** Open `https://pipeline.ronveen.com` in Safari → **File → Add to Dock…**
- **iOS:** Open `https://pipeline.ronveen.com` in Safari → **Share → Add to Home Screen**

---

## Environment Variables Reference

| Variable | Description | Local Default |
| :--- | :--- | :--- |
| `SPRING_DATASOURCE_URL` | PostgreSQL JDBC URL | `jdbc:postgresql://localhost:5432/pipeline` |
| `SPRING_DATASOURCE_USERNAME` | Database username | `pipeline` |
| `SPRING_DATASOURCE_PASSWORD` | Database password | `pipeline` |
| `GITHUB_CLIENT_ID` | GitHub OAuth App Client ID (production) | `not-configured` |
| `GITHUB_CLIENT_SECRET` | GitHub OAuth App Client Secret (production) | `not-configured` |
| `APP_ALLOWED_GITHUB_ID` | Allowed numeric GitHub user ID (production) | *(empty — denies all)* |
| `PORT` | HTTP port | `8080` |
