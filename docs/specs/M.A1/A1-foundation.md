# Spec: A1 — Foundation

**Status:** in progress (built and reviewed; done after the first green CI run, AC13)  **Milestone:** M.A1  **Last updated:** 2026-12-18

## 1. Purpose
Create an empty but complete project skeleton where every guardrail in `ARCHITECTURE.md` is installed **and proven to work**. After A1, any code that breaks the architecture rules, leaks a secret or ignores the design tokens fails the build automatically. No NCM features are built in A1.

## 2. Context
- **Depends on:** nothing. This is the first milestone.
- **Depended on by:** everything.
- **Governing rules:** `docs/ARCHITECTURE.md` (all sections). Where this spec and ARCHITECTURE.md seem to disagree, stop and log it; don't choose.
- **Out of scope:** user accounts, login, Spring Security, Spring Session, WebSockets, any NCM entity or table, email, map, PWA, production deployment to the server, Let's Encrypt certificate issuance (domain TBD), any feature from M.A2 onward.

## 3. What must exist at the end of A1

### 3.1 Repository structure
As in ARCHITECTURE §2: `backend/`, `frontend/`, `docker/`, `docs/`, `design/`, root `pom.xml` (aggregator), Maven wrapper, `.env.example`, `.gitignore`, `.gitattributes`, `.editorconfig`.

### 3.2 Backend skeleton
- Spring Boot 4.x on Java 25, Maven module `backend`, base package `com.ncm`.
- Packages created only where A1 uses them: `common/` (domain exceptions + `GlobalExceptionHandler` per ARCHITECTURE §5.3, §5.6) and `system/` (below).
- **Reference endpoint — the `system` feature.** `GET /api/v1/system/info` returns `{ "name": "NCM", "version": "<build version>" }`. It must follow the full standard pattern: `SystemInfoController` (thin, ARCHITECTURE §4.3) → `SystemInfoService` → `SystemInfoResponse` record. No repository or entity. This is the template every future controller copies, so it must be exemplary.
- Flyway configured, with a single baseline migration `V1__enable_postgis.sql` that enables the PostGIS extension and nothing else.
- **Database setup** (see §3.7 for where it runs):
  - Database `ncm` created on container first start.
  - Three roles, all passwords from env vars:
    | Role | Purpose | Privileges |
    |---|---|---|
    | `postgres` (superuser) | Container administration only | Never used by the app |
    | `ncm_migrator` | Runs Flyway migrations | Owns the `ncm` schema; can create/alter/drop objects |
    | `ncm_app` | Used by the running application | `SELECT, INSERT, UPDATE, DELETE` on tables and `USAGE` on sequences in the schema, granted via default privileges so future tables are covered automatically. No DDL. |
  - Application schema `ncm`, owned by `ncm_migrator`. The `public` schema is not used for app tables.
  - Spring uses `ncm_app` for its datasource and `ncm_migrator` only for Flyway (`spring.flyway.user`). Flyway runs only in the separate `migrate` deployment step, never in the running app (§7, decision 0001).
  - The PostGIS extension itself is created by the init script as superuser (extensions need elevated rights); the Flyway baseline verifies it exists.
- `spring.jpa.hibernate.ddl-auto=validate` in all profiles.
- Profiles `dev`, `test`, `prod` (ARCHITECTURE §12). All secrets/connection details come from env vars.
- Actuator with only `health` exposed.
- Logging: plain text in `dev`, JSON in `prod`.
- Lombok, MapStruct and `lombok-mapstruct-binding` configured as annotation processors per ARCHITECTURE §4.7 (proven by a compile, even if no mapper exists yet).

### 3.3 Frontend skeleton
- Vite + React + TypeScript (strict), npm. Folder structure per ARCHITECTURE §9.1.
- **Generated API client:** a script `npm run generate-api` produces `src/api/` from the backend's OpenAPI spec. `src/api/` is marked generated and excluded from lint/format.
- **Reference page:** one page at `/` that shows "NCM" and the version from `GET /api/v1/system/info`, fetched through the generated client and a TanStack Query hook (`useSystemInfo`) — the template future features copy.
- **Theme:** `tokens.css` with Day and Night token sets (ARCHITECTURE §9.5), a Day/Night toggle on the reference page using a Radix primitive, choice remembered in the browser for now (no user accounts yet). Initial token values: neutral placeholders until designs are applied; owner will supply/approve real values.
- React Router set up with the single route.

### 3.4 Quality gates (all run by `./mvnw verify` from the root)
- Backend: compile, Spotless check (google-java-format), PMD CPD, unit + integration tests, ArchUnit `ArchitectureTest`, JaCoCo (≥ 80% line coverage on `*Service` classes).
- Frontend (run from Maven via the frontend build plugin): `generate-api`, TypeScript compile, ESLint, Prettier check, Stylelint, Vitest.
- **ArchitectureTest** implements every rule in ARCHITECTURE §4.4 that ArchUnit can express, plus: no field injection, no `@Data`/`@Value`/`@SneakyThrows`, controllers don't depend on repositories, DTO records live in `dto` packages.
- **Stylelint** forbids: hard-coded colors (hex, rgb, hsl, named colors), `!important`, ID selectors, selectors deeper than two levels. Exempt: `tokens.css`.
- **ESLint** forbids importing one `features/*` folder from another (ARCHITECTURE §9.1).

### 3.5 Tests
- Integration tests use **Testcontainers** with a PostgreSQL 18 + PostGIS image (never H2).
- One base integration-test setup that future tests reuse (single shared container).
- Tests for the reference endpoint: service unit test, `@WebMvcTest` for the controller, one full integration test hitting the real database (proves Flyway + PostGIS).
- Vitest test for the reference page (renders the version from a mocked API).
- Playwright installed with one smoke test: page loads, version shows, Day/Night toggle switches `data-theme`. (Playwright runs in CI and on demand; it need not run inside `./mvnw verify` if that makes the local loop too slow — log the decision.)

### 3.6 Secrets protection
- `.gitignore` per ARCHITECTURE §8.1 (already in the first commit; verify, don't weaken).
- gitleaks: a pre-commit hook (installed via a documented one-time command in `README.md`) and a CI step.
- `.env.example` lists every env var A1 uses, with placeholder values.

### 3.7 Docker
- `docker/backend.Dockerfile` (multi-stage: build with JDK 25, run on a JRE 25 image, non-root user).
- `docker/frontend.Dockerfile` (build the React app, output static files into the nginx image).
- `docker/nginx/` config: serves the React build, proxies `/api/` to backend; `/ws` proxy block included and commented as "used from A2"; HTTP→HTTPS redirect; `listen 443 ssl` + `http2 on`; hashed assets cached long-term, `index.html` not cached; domain read from an env var.
- `docker/postgres/init/` init script(s), run automatically by the Postgres image on first start of an empty volume: create database, roles, schema, default privileges and the PostGIS extension, reading passwords from env vars. Idempotent where possible.
- `docker-compose.yml` (dev): `postgres`, `migrate` (one-off, added by owner decision, §7), `backend`, `nginx`. Postgres data in a named volume. Only nginx exposes ports to the host. Local HTTPS uses a self-signed certificate created by a documented script (`docker/scripts/dev-cert.sh`); certificates are git-ignored.
- `docker-compose.prod.yml`: same services, production profile, env from the external `.env` file (ARCHITECTURE §12), Let's Encrypt certificate paths configured but issuance left for the deployment milestone.

### 3.8 CI and repo automation
- `.github/workflows/ci.yml`: on push and pull request, sets up JDK 25 + Node, runs gitleaks, then `./mvnw verify`, then the Playwright smoke test against the built app. Default `permissions: contents: read`.
- `.github/dependabot.yml`: weekly updates for Maven, npm, Docker and GitHub Actions.

### 3.9 Documentation
- `README.md`: what NCM is (one paragraph, link to PRODUCT.md), prerequisites, one-time setup (gitleaks hook, dev certificate, `.env` from `.env.example`), how to run, how to run checks.
- `CLAUDE.md` "Commands" section updated to match the real commands, if they differ.

## 4. Rules
- R1. Every dependency added must be one named in ARCHITECTURE §1 or required to run a tool named in it. Anything else: stop and ask (CLAUDE.md).
- R2. Versions: use the latest stable release of each tool compatible with Java 25 and Spring Boot 4.x, and record the chosen versions in `PROGRESS.md` for owner review. Lombok ≥ 1.18.42.
- R3. No placeholder or example code beyond the `system` reference feature and its page.
- R4. Each quality gate in §3.4 must be **proven**: deliberately break it, show it fails, then remove the breakage (see AC2–AC6). Record each proof in `PROGRESS.md`. The deliberate violations must not be committed.

## 5. Acceptance criteria
- AC1. Given a fresh clone with prerequisites installed, when `./mvnw verify` runs, then it passes.
- AC2. Given a controller that calls a repository directly, when `./mvnw verify` runs, then `ArchitectureTest` fails naming the rule.
- AC3. Given a class using `@Autowired` field injection or Lombok `@Data`, then `./mvnw verify` fails.
- AC4. Given a `.module.css` file containing `color: #ff0000`, then Stylelint fails the build.
- AC5. Given a file in `features/a/` importing from `features/b/`, then ESLint fails the build.
- AC6. Given a commit containing a realistic-looking fake API key, then the gitleaks pre-commit hook blocks it.
- AC7. Given a duplicated block of Java code over the CPD threshold, then PMD CPD fails the build.
- AC8. Given `docker compose up` with a `.env` copied from `.env.example`, then `https://localhost` serves the reference page showing the app version, and `http://localhost` redirects to HTTPS.
- AC9. Given the running dev stack, then the HTTP/2 protocol is used for `https://localhost` (verifiable with `curl -I --http2 -k`).
- AC10. Given the reference page, when the Day/Night toggle is clicked, then `data-theme` switches and colors change using only token values; reloading keeps the choice.
- AC11. Given a backend endpoint change, when `npm run generate-api` hasn't been re-run and the frontend uses the old shape, then the build fails (TypeScript compile error).
- AC12. Given the database container, then the `postgis` extension is enabled by the Flyway baseline migration, and the integration test confirms it.
- AC13. Given a push to GitHub, then the CI workflow runs gitleaks, `./mvnw verify` and the Playwright smoke test, and passes. *(Verified by the owner after pushing.)*
- AC15. Given a fresh database volume, when the stack starts, then database `ncm`, roles `ncm_migrator` and `ncm_app`, schema `ncm` and the PostGIS extension all exist, created by the init script.
- AC16. Given the running app, then it connects as `ncm_app`, Flyway runs as `ncm_migrator`, and an integration test proves `ncm_app` cannot create or drop a table but can read and write rows in a table created by a migration.
- AC17. Given any database password, then it appears only in `.env` (git-ignored) and as a placeholder in `.env.example`, nowhere else in the repo.
- AC14. Given a request to an unknown API path, then the response is a Problem Details (RFC 9457) body with a `code` property, produced by `GlobalExceptionHandler`.

## 6. Open questions
- Q1. Exact PostGIS Docker image tag for PostgreSQL 18 — Claude proposes one in PROGRESS.md; owner approves.
- Q2. Real design token values — owner supplies from the PNG designs (or approves placeholders for now).
- Q3. CPD threshold (tokens/lines) — Claude proposes a standard value; owner approves.

## 7. Decisions made during build
- 2026-12-16: Owner requested database creation and users in A1 (added §3.2 database setup, AC15–AC17). Still no NCM feature tables in A1.
- 2026-12-16: Owner decided `docker-compose.yml` and `docker-compose.prod.yml` live in the repo root, not `docker/` (ARCHITECTURE §2 updated).
- 2026-12-16: Q3 resolved. Owner approved a CPD threshold of 100 tokens (the Maven PMD plugin default), main code only.
- 2026-12-16: `prod` logs JSON through Spring Boot's built-in structured logging (ECS format), so no logging dependency was added. `application-dev.yml` and `application-test.yml` are created when they have settings to hold.
- 2026-12-16: Owner approved banning Lombok annotations through `backend/lombok.config` instead of `ArchitectureTest` (§3.4). They don't survive compilation, so ArchUnit can't see them; `lombok.config` fails the compile instead. Exception: Lombok 1.18.48 ignores its own `@SuperBuilder` setting, so `ArchitectureTest` detects the class it generates.
- 2026-12-16: Owner confirmed that entities never reference another feature's entities (ARCHITECTURE §4.4). Links between features are stored as IDs.
- 2026-12-16: Q1 resolved. Owner approved `postgis/postgis:18-3.7`. The init folder is mounted over the image's own, so only the `postgis` extension is installed (no topology).
- 2026-12-16: The Compose project is named `ncm` explicitly, so it can't collide with other projects started from a folder of the same name.
- 2026-12-16: Owner approved a second migration, `V2__restrict_flyway_history.sql` (§3.2 allowed only V1). It removes all of `ncm_app`'s access to Flyway's history table, which the default privileges would otherwise grant.
- 2026-12-16: Owner approved `spring.jpa.open-in-view: false`, so database access stays inside services.
- 2026-12-16: Integration tests extend `IntegrationTest` and run in the normal test phase, so `./mvnw verify` needs Docker running. They use the image named in `docker-compose.yml`.
- 2026-12-16: Owner decided that migrations run as a separate deployment step, not inside the running app (changes §3.2). The running app never receives the `ncm_migrator` password. Built in T10 (see the `migrate` entry below and decision 0001).
- 2026-12-16: Error codes: `NotFoundException`, `PermissionDeniedException` and `ConflictException` use the HTTP status name (`NOT_FOUND`, `FORBIDDEN`, `CONFLICT`), as do errors Spring raises itself. `BusinessRuleException` carries its own code. Unexpected errors are logged and return a generic 500, so internal details never reach the caller.
- 2026-12-16: The OpenAPI document is generated by a test into `backend/target/openapi.json`. The running app doesn't serve it, so the API isn't advertised.
- 2026-12-16: Owner decisions for T8, T9 and T13: the API client is generated by `@hey-api/openapi-ts`; the first visit is always Day mode; read-only GitHub lookups are allowed for pinning CI actions to exact commits.
- 2026-12-16: Stylelint also rejects fixed lengths for spacing, font size, radius and shadow, because ARCHITECTURE §9.5 requires tokens for those too. Element selectors are rejected in `.module.css` files.
- 2026-12-16: npm is configured not to run dependencies' install scripts (`frontend/.npmrc`), which blocks a common supply-chain attack.
- 2026-12-16: The generated `frontend/src/api/` is committed, so the Docker build and IDEs work without building the backend first. Maven regenerates it on every build.
- 2026-12-16: The Day/Night choice is kept in the browser (`localStorage`) and applied before the first render. The toggle sits in a shared header (`AppLayout`). **Replaced by A2B.1:** the header is now `SiteHeader`, and `/` is the home page, which still shows the version.
- 2026-12-16: Migrations run in a one-off `migrate` service: the backend image with Flyway switched on, which exits when done. The backend starts only if it succeeded. Flyway is off in the running app, which never gets the `ncm_migrator` password.
- 2026-12-16: `docker-compose.prod.yml` holds only the production differences and is used together with `docker-compose.yml`.
- 2026-12-16: Container hardening beyond the spec: nginx also runs as non-root, all Linux privileges are dropped, the backend's file system is read-only, and the database is on an internal network that nginx can't reach. nginx sends standard security headers; HSTS only in production, because on `localhost` it would break the dev server.
- 2026-12-16: gitleaks runs from its pinned Docker image, so nothing extra needs installing. If Docker is not running, the hook blocks the commit instead of skipping the scan. A custom rule catches real NCM database passwords outside `.env`.
- 2026-12-16: The Playwright smoke test runs on demand and in CI, not in `./mvnw verify`, because it needs the whole Docker stack running.
- 2026-12-18: The A1 review (`REVIEW.md`) led to fixes in `docs/specs/M.A1/A1-review-fixes.md`. They change some decisions above: unexpected errors now return an `errorId`, and exception messages are logged only in `dev`; version conflicts return 409; the `migrate` step will run only Flyway (decision 0002). See that spec's §7.
