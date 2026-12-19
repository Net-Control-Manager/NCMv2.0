# TASKS — Sprint 1: M.A1 Foundation

**Spec:** `docs/specs/A1-foundation.md`  **Branch:** `sprint/2026-12-16`
Do tasks in order. One task = one commit (`A1: <what changed>`). Done = `./mvnw verify` green (from T2 onward).
"Prove" = break the guardrail on purpose, confirm the failure, remove the breakage, record it in PROGRESS.md. Never commit the breakage.

- [x] **T1. Repository scaffolding.** Root files: aggregator `pom.xml`, Maven wrapper, `.gitattributes`, `.editorconfig`, verify `.gitignore` covers §8.1 of ARCHITECTURE, `.env.example` (start empty, grows per task), folder layout per spec §3.1. Record chosen tool versions in PROGRESS.md (R2). *(Spec §3.1, R1, R2)*

- [x] **T2. Backend skeleton + quality tooling.** `backend` module, Spring Boot 4.x / Java 25, `com.ncm` package, profiles `dev/test/prod`, Actuator health only, logging per profile. Annotation processors (Lombok ≥ 1.18.42, MapStruct, binding) per ARCHITECTURE §4.7. Spotless, PMD CPD (propose threshold → Q3), JaCoCo wired into `verify`. *(§3.2, §3.4; AC7 proof)*

- [x] **T3. ArchitectureTest.** ArchUnit rules for ARCHITECTURE §4.4 plus spec §3.4 extras (no field injection, banned Lombok annotations, DTOs in `dto` packages). Prove each rule fails when violated. *(§3.4; AC2, AC3 proofs)*

- [x] **T4. Database container + roles.** `docker/postgres/init/` scripts: database `ncm`, roles `ncm_migrator` and `ncm_app`, schema `ncm`, default privileges, PostGIS extension, passwords from env. Minimal `docker-compose.yml` with only the `postgres` service and a named volume. Propose PostGIS image tag (→ Q1). Add DB env vars to `.env.example`. *(§3.2 database setup; AC15, AC17)*

- [x] **T5. Flyway + persistence config + test base.** Datasource as `ncm_app`, Flyway as `ncm_migrator`, default schema `ncm`, `ddl-auto=validate`, `V1__enable_postgis.sql`. Shared Testcontainers base (same PostGIS image, same init scripts). Integration tests: PostGIS enabled; `ncm_app` can read/write a migration-created test table but cannot create/drop tables (test table lives only in test migrations/resources). *(§3.2, §3.5; AC12, AC16)*

- [x] **T6. Error handling + reference endpoint.** `common/` domain exceptions and `GlobalExceptionHandler` (Problem Details with `code`). `system` feature: `SystemInfoController` → `SystemInfoService` → `SystemInfoResponse`. Service unit test, `@WebMvcTest`, one integration test. springdoc OpenAPI generation. This code is the pattern every future feature copies; keep it exemplary. Remove `allowEmptyShould(true)` from the `ArchitectureTest` rules that now have classes to check (added in T3). *(§3.2, §5; AC14)*

- [x] **T7. Frontend skeleton + tooling.** Vite/React/TS strict, npm, folder layout per ARCHITECTURE §9.1, React Router. ESLint (incl. no cross-feature imports), Prettier, Stylelint (spec §3.4 rules), Vitest. Frontend build + checks run from `./mvnw verify`. Prove ESLint and Stylelint rules. *(§3.3, §3.4; AC4, AC5 proofs)*

- [x] **T8. Generated API client + reference page.** `npm run generate-api` from the OpenAPI spec into `src/api/` (excluded from lint/format), regenerated during the Maven build. `useSystemInfo` TanStack Query hook; `/` page showing name + version. Vitest test with mocked API. Prove AC11 (stale client breaks the build). *(§3.3; AC11)*

- [x] **T9. Theme + Day/Night toggle.** `tokens.css` with Day/Night sets (placeholder neutral values → Q2), Radix-based toggle, `data-theme` attribute, choice persisted in the browser. Reference page styled only with tokens via its `.module.css`. *(§3.3; AC10)*

- [x] **T10. Docker images + nginx.** Backend and frontend Dockerfiles (multi-stage, non-root). nginx config: static files, `/api/` proxy, commented `/ws` block, HTTPS + HTTP/2, HTTP→HTTPS redirect, caching rules, domain from env. `dev-cert.sh` for a self-signed dev certificate (git-ignored). Complete `docker-compose.yml`; add `docker-compose.prod.yml`. Require the backend's variables in Compose with `${VAR:?}`, because Spring doesn't name a missing one (found in T5). Run migrations as a separate deployment step before the backend starts, and never give the running backend the `ncm_migrator` password (owner decision, spec §7). *(§3.7; AC8, AC9)*

- [x] **T11. Secrets protection.** gitleaks config, pre-commit hook + one-time install command. Prove a fake key is blocked. Audit repo: no passwords outside `.env`/`.env.example` placeholders. *(§3.6; AC6, AC17)*

- [x] **T12. Playwright smoke test.** Page loads over the dev stack, version shows, Day/Night toggle switches `data-theme`. Document how to run it; log whether it's in `verify` or CI-only. *(§3.5; AC10)*

- [x] **T13. CI + Dependabot.** `.github/workflows/ci.yml` (read-only permissions; gitleaks → `./mvnw verify` → Playwright) and `.github/dependabot.yml`. Can't be verified locally beyond syntax; AC13 is verified by the owner after pushing. *(§3.8; AC13)*

- [x] **T14. Docs + final check.** README per spec §3.9; update CLAUDE.md "Commands" if they changed. Fresh-clone test: clone into a temp folder, follow README, run `./mvnw verify` and `docker compose up`. Confirm every AC has a test or a recorded proof; list any that don't in PROGRESS.md. Fill in spec §7. *(§3.9; AC1)*

## Review fixes (spec A1-review-fixes)
Spec: `docs/specs/A1-review-fixes.md` (from `REVIEW.md`). One task = one commit (`<code>: R<n> <what changed>`).

- [x] **R1. Map optimistic-lock failures to HTTP 409.** *(A1.2)*
- [x] **R2. Stop logging exception messages outside `dev`; return an error ID.** *(A1.2)*
- [x] **R3. CI fails when the committed API client is out of date.** *(A1.1)*
- [x] **R4. A missing or stale OpenAPI document fails the frontend build.** *(A1.2)*
- [x] **R5. Automated test for AC9 (HTTP/2).** *(A1.1)*
- [x] **R6. Pin every container image by digest.** *(A1.1)*
- [x] **R7. Ban Lombok's `@Jacksonized` if it isn't banned already.** *(A1.2)*
- [x] **R8. Stylelint: component CSS may not define custom properties.** *(A1.2)*
- [x] **R9. ESLint config works from any working directory.** *(A1.2)*
- [x] **R10. Keep Node-only types out of browser code.** *(A1.2)*
- [x] **R11. Integration tests find their files regardless of working directory (only if it reproduces).** *(A1.2)*
- [x] **R12. Investigate the `migrate` service: analysis only, no fix.** *(A1.1)*
- [x] **R13. Move open follow-ups into TASKS.md.** *(A1.2)*

## Needs owner
- Q1: PostGIS image tag: resolved 2026-12-16, owner approved `postgis/postgis:18-3.7`.
- Q2: Real design token values (placeholders until then).
- Q3: CPD threshold: resolved 2026-12-16, owner approved 100 tokens, main code only.
- After push: confirm CI green (AC13), then make the CI check required on `main`.
- Q4: How should database updates run before the app starts? Resolved 2026-12-18: owner approved **option C** (decision `docs/decisions/0002-migrate-step-runs-only-flyway.md`). The analysis below is kept for reference. (Review finding 4, R12. Proof in PROGRESS.md.)
  - **What breaks, and when:** a deployment first runs a short "update the database" step, then starts the app. That step currently starts a full copy of the app just to apply the updates. Today that copy finishes and stops. Once we add the first job that runs on a timer (the FCC licence sync and weather polling are planned), the copy never stops: the timer keeps it running. The real app then never starts, and the site's API is down after every deployment. I confirmed this with a throwaway timer job: the update step was still running after 2 minutes, the app never started, and the API returned errors (502). The same test showed a second problem: any work the app does at startup (such as an import or a call to an outside service) also runs inside the update step. That step holds the one password that can change the database's structure.
  - **Option A: a "database update only" mode of the app.** The update step tells the app to skip timers and startup work and stop as soon as the updates are done. *Changes:* a setting for the update step, and every timer job and startup task must be marked to skip in that mode; a code check can catch any that aren't. *Cost:* small, but it's a rule every future feature has to follow. *Security:* the full app still starts with the powerful password, just with less of it running. A mistake in one feature brings the problem back.
  - **Option B: the official Flyway tool image.** A separate, ready-made program from the makers of our database-update tool applies the same update files. None of our app code runs with the powerful password. *Changes:* one more container image in the setup (pinned like the others), with the database settings repeated for it. *Cost:* that image's Flyway version must be kept in step with the one Spring Boot uses, by hand, because Dependabot updates them separately. If they drift apart, the update step and the app could disagree about the database's update history.
  - **Option C (recommended): a small "update the database" program inside our own app file.** The update step starts a tiny separate entry point in the same app file. It runs only the database-update tool and then stops, and nothing else in the app is started. *Changes:* one short class (about 20 lines) plus a different start command for the update step. *Cost:* the database settings (schema name, user) are set in two places, the app config and this class. *Security:* like B, only the database-update tool runs with the powerful password. It also needs no extra image, and the tool's version stays the one Spring Boot uses, so nothing can drift apart.
  - **Recommendation: C.** It's as safe as B without B's upkeep, and unlike A it doesn't depend on every future feature remembering a rule. B is a good second choice if you'd rather keep the database updates fully separate from our app.

## Follow-ups
Carry this section and any open "Needs owner" items into the next sprint's TASKS.md; they are not recorded anywhere else.

- Before the first `@Scheduled` job or startup runner (likely A2.3/A2.4, FCC import and sync): build decision 0002 (Q4 option C), a migration-only entry point that runs only Flyway, and switch the `migrate` service to it. Needs a short spec or task first.
- First endpoint that returns a `Location` header: set `server.forward-headers-strategy` so links use the public HTTPS address (nginx already sends the headers).
- Production deployment: the Let's Encrypt private key must be readable by nginx, which runs as user 101.
- First entity and repository (M.A2): repeat the entity-isolation proof with the real `jakarta.persistence.Entity`.
- A2.1 (Spring Security): the catch-all in `GlobalExceptionHandler` will also catch Spring Security's `AccessDeniedException` and `AuthenticationException` and return 500. Let them through to Spring Security (or map them to 403/401 with codes), with a test for each.
- First feature that stores a location: add `hibernate-spatial`.
- First request body: add `spring-boot-starter-validation`.
- `@hey-api/openapi-ts` update: remove the npm `overrides` block in `frontend/package.json` once it ships patched `cross-spawn`, `semver` and `js-yaml`. Dependabot won't update overrides.
- `@hey-api/openapi-ts` update: if it starts failing on a missing input file, remove the file check in `frontend/openapi-ts.config.ts` (R4).
- gitleaks update: the image version **and digest** are set by hand in `.githooks/pre-commit` and `.github/workflows/ci.yml`. Dependabot doesn't update them. Keep them identical.
- Node update: the version is set in three places: `frontend/pom.xml`, `.github/workflows/ci.yml` and `docker/frontend.Dockerfile`. Dependabot updates only the Dockerfile, so update the other two by hand in the same PR.
- Lombok update: check the jar's `flagUsage` keys for new annotations, and ban any that aren't on the ARCHITECTURE §4.7 allowed list in `backend/lombok.config` (R7).
- JDK update: the build prints JDK warnings from Lombok (`sun.misc.Unsafe`) and the Byte Buddy test agent. They're harmless on Java 25 but may break the build on a later JDK.
- Each review: check what ArchUnit can't. Entities and repositories are package-private, `@Setter` is used only on entities, and `@Builder` is never used on entities.
- Production deployment: nginx's port-80 server must serve `/.well-known/acme-challenge/` instead of redirecting it, or Let's Encrypt renewal fails.
- Production deployment: `docker-compose.prod.yml` has only been checked for valid configuration; it has never been run.

## Blocked
- (none)