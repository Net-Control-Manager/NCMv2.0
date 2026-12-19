# Review: sprint/2026-12-16 (A1.1 Docker Architecture, A1.2 Project Architecture)

**Reviewed:** 2026-12-18, `git diff main...sprint/2026-12-16` (15 commits, T1–T14)
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/specs/A1-foundation.md`

## Summary

The sprint is in good shape. `./mvnw verify` passes on a clean run during this review: 38 backend tests, plus the frontend build, lint and Vitest. The working tree stayed clean afterwards, so the generated `src/api/` is deterministic and matches the committed copy. Every acceptance criterion has a test or a recorded proof, apart from AC9 (finding 7) and AC13 (needs the push). Each task is one commit, and every commit updates TASKS.md and PROGRESS.md.

No finding below is a bug in what runs today. Findings 1–4 are traps in the template code that future features will copy, or in the deployment flow, and they will turn into bugs as soon as M.A2 or the first scheduled job lands. They are cheapest to fix now.

---

## Findings (most serious first)

### 1. Catch-all exception handler will turn security and version-conflict errors into HTTP 500
- **File:** `backend/src/main/java/com/ncm/common/GlobalExceptionHandler.java:41-49`
- **Rule:** ARCHITECTURE §4.8 (a version conflict returns 409), §5.2 (401/403), §8 (authorization in services, method security)
- **Problem:** `toProblem(Exception)` catches every exception that a controller or service throws and isn't handled more specifically. Once Spring Security arrives (A2.1), method security on service methods throws `AccessDeniedException` / `AuthenticationException` inside the DispatcherServlet. This handler catches them before Spring Security's `ExceptionTranslationFilter` sees them, so the caller gets a 500 (logged at ERROR) instead of 401/403. Likewise, `ObjectOptimisticLockingFailureException` from the first `@Version` entity will become a 500, not the 409 that §4.8 requires. The current tests can't catch this, because neither exception exists yet.
- **Fix:** Add a TASKS.md follow-up for A2.1: rethrow Spring Security exceptions from the catch-all (or map them explicitly to 401/403), and map `OptimisticLockingFailureException` to 409 / `CONFLICT`. Add a test for each to `GlobalExceptionHandlerTest`.

### 2. Catch-all handler logs full exception messages, which will include personal data
- **File:** `backend/src/main/java/com/ncm/common/GlobalExceptionHandler.java:44`
- **Rule:** ARCHITECTURE §8 and §12, CLAUDE.md Security ("Never log emails, phone numbers, passwords, codes or locations")
- **Problem:** `log.error("Unexpected error", exception)` writes the exception message and its cause chain. PostgreSQL constraint errors carry the row values (e.g. `Key (email)=(someone@example.com) already exists`), and JPA/validation exceptions often include field values. This class is the pattern every feature relies on, so from M.A2 onward personal data would go to the logs, and in prod to the JSON log stream.
- **Fix:** Decide the policy now, while there is one call site. For example, log the exception type and a generated error ID (also returned in the Problem Details as `errorId`), and log the stack trace without messages. Or keep full detail only in `dev`. Record the decision in spec §7.

### 3. CI doesn't check that the committed API client is current, so a stale client can ship
- **File:** `.github/workflows/ci.yml:43-44`, `docker/frontend.Dockerfile:5`
- **Rule:** ARCHITECTURE §5.5 (frontend must compile against freshly generated types); spec §7 decision to commit `src/api/`
- **Problem:** `./mvnw verify` regenerates `frontend/src/api/` before compiling, so CI always checks the **fresh** client. The Docker image, however, builds from the **committed** client. If a developer changes an endpoint and forgets to commit the regenerated files, CI is green but the image served by nginx (and later deployed) uses the old API shape. AC11's protection doesn't cover what actually ships.
- **Fix:** After the Verify step in CI, add `git diff --exit-code -- frontend/src/api` so CI fails when the committed client differs from the generated one.

### 4. The `migrate` service starts the whole application and will hang once scheduled jobs exist
- **File:** `docker-compose.yml:35-49`
- **Rule:** ARCHITECTURE §12 (scheduled jobs use `@Scheduled` in the owning feature); owner decision in spec §7 (migrations run as a separate step that exits)
- **Problem:** `migrate` runs the full backend with only the web server turned off. For now that works, because the context starts, Flyway runs and the JVM exits. Once a feature adds `@Scheduled` jobs (FCC sync, weather polling, both planned), `ApplicationRunner`s or startup calls to external services, those also run inside `migrate`. Scheduler threads are non-daemon, so the container never exits, and `backend` (which waits for `service_completed_successfully`) never starts. Startup side effects such as an FCC import would also run once per deployment, as a role that holds the migrator password.
- **Fix:** Either run migrations with something that only migrates (the official Flyway image or CLI, against the same `db/migration` folder), or add a `migrate` profile that disables scheduling and runners and exits explicitly after Flyway. Put it in TASKS.md Follow-ups so it lands before the first `@Scheduled` job.

### 5. Container images are pinned by tag, not digest, unlike the CI actions
- **Files:** `.githooks/pre-commit:8`, `.github/workflows/ci.yml:29`, `docker/backend.Dockerfile:1,11`, `docker/frontend.Dockerfile:1,9`, `docker-compose.yml:19`
- **Rule:** Owner's security-first approach; T13's own reasoning ("a version tag can be moved to other code, a commit can't")
- **Problem:** The GitHub Actions are pinned to commit SHAs, but every Docker image is pinned by a mutable tag. The gitleaks image matters most: it receives every staged diff on every developer machine and mounts the full repository in CI. A re-pushed `v8.30.1` tag would run unreviewed code with that access. The same applies to the build images (`eclipse-temurin`, `node`) and runtime images (`nginx-unprivileged`, `postgis`).
- **Fix:** Pin as `image:tag@sha256:<digest>`. Dependabot keeps digests updated for the Docker and Compose ecosystems, and for the gitleaks image too if it is referenced from a file Dependabot scans.

### 6. API client can be generated from a stale OpenAPI document locally
- **Files:** `backend/src/test/java/com/ncm/OpenApiDocumentIntegrationTest.java:36`, `frontend/openapi-ts.config.ts:4`
- **Rule:** AC11; ARCHITECTURE §5.5
- **Problem:** `backend/target/openapi.json` is written as a side effect of a test. With `./mvnw verify -DskipTests`, `-Dtest=…`, or `-pl frontend`, the test doesn't run and the frontend silently generates from whatever file an earlier build left in `target/`. A local build then passes against an old API. CI is unaffected because it starts from a clean checkout.
- **Fix:** Make a missing or stale document fail loudly, for example by deleting `target/openapi.json` early in the backend build (`maven-clean-plugin` execution in `initialize`) so a skipped test means a failed generation. Or document in CLAUDE.md that `-DskipTests` is not supported.

### 7. AC9 (HTTP/2) has no automated test
- **File:** `frontend/e2e/smoke.spec.ts`
- **Rule:** ARCHITECTURE §10 ("Every acceptance criterion … maps to at least one test, named after it")
- **Problem:** AC9 was checked once by hand with curl (T10). It's a behaviour of the running stack, not a quality gate, so a "proof" doesn't cover it the way R4 allows for AC2–AC7. A later nginx change could drop `http2 on;` unnoticed.
- **Fix:** Add `AC9_servesHttp2` to the smoke test, e.g. assert `performance.getEntriesByType('navigation')[0].nextHopProtocol === 'h2'`, or add a CI step `curl -skI --http2 https://localhost | head -1 | grep -q 'HTTP/2'`.

### 8. Dependencies added without recorded owner approval
- **Files:** `frontend/package.json:25-57`, PROGRESS.md T7 and T8
- **Rule:** CLAUDE.md "Things you must NOT do" (add a dependency); spec R1
- **Problem:** T7 lists `eslint-plugin-import-x`, `eslint-plugin-react-hooks`, `eslint-config-prettier` and `stylelint-config-standard` as "lint-only dependencies the docs don't name", with no ⚠️ and no approval in spec §7. `eslint-plugin-import-x` is arguably "required to run a tool" (AC5), but the other three are choices. T8's `overrides` block forces versions of transitive dependencies, which is also a dependency change. Compare `@hey-api/openapi-ts`, which was properly approved in spec §7.
- **Fix:** Owner approves (or rejects) these explicitly, recorded in spec §7.

### 9. Follow-ups live only in PROGRESS.md, where future sessions won't act on them
- **Files:** `TASKS.md` "Follow-ups", `PROGRESS.md` T5, T6, T8, T13
- **Rule:** CLAUDE.md (no TODOs without a TASKS.md entry). Sessions start from TASKS.md, not old PROGRESS entries.
- **Problem:** These open items aren't in TASKS.md:
  - Remove the npm `overrides` once `@hey-api/openapi-ts` updates its dependencies (T8). Dependabot won't touch them, so they can end up pinning an *older* version than the generator needs.
  - gitleaks version is set by hand in two places: `.githooks/pre-commit` and `ci.yml` (T13).
  - The Node version is set in **three** places: `frontend/pom.xml`, `ci.yml` and `docker/frontend.Dockerfile`. T13 names only the first two. Dependabot *will* bump the Dockerfile, so the three will drift on the first Docker PR.
  - Add `hibernate-spatial` with the first location (T5), and `spring-boot-starter-validation` with the first request body (T6).
  - Review-only checks that ArchUnit can't do: entities/repositories package-private, `@Setter` only on entities, no `@Builder` on entities (T3).
- **Fix:** Copy them into TASKS.md "Follow-ups".

### 10. Lombok ban list may miss `@Jacksonized` (unverified)
- **File:** `backend/lombok.config`
- **Rule:** ARCHITECTURE §4.7 ("any annotation not in the allowed list" is banned)
- **Problem:** `@Jacksonized` sits in `lombok.extern.jackson` and has its own `lombok.jacksonized.flagUsage` key, so `lombok.experimental.flagUsage` likely doesn't cover it. It works together with the allowed `@Builder`, so it would compile today. I didn't test this (review sessions don't change code).
- **Fix:** Try it in a scratch class. If it compiles, add `lombok.jacksonized.flagUsage = error`.

### 11. Stylelint's fixed-length rule can be bypassed through local custom properties
- **File:** `frontend/stylelint.config.js:11-13`
- **Rule:** ARCHITECTURE §9.5 (spacing/type/radius/shadow only from tokens)
- **Problem:** `declaration-property-value-disallowed-list` checks only `margin`, `padding`, `gap`, etc. A component's `.module.css` can declare `--gap: 4px;` and then use `gap: var(--gap)`, which passes. Colors aren't affected, because the color rules check every value.
- **Fix:** In the `**/*.module.css` override, forbid defining custom properties at all (e.g. `custom-property-pattern` that matches nothing, or `property-disallowed-list: ['/^--/']`). Tokens belong in `tokens.css` only.

### 12. Production nginx will block Let's Encrypt renewals
- **File:** `docker/nginx/ncm.conf.template:3-7`
- **Rule:** ARCHITECTURE §12 (certificate renewed automatically)
- **Problem:** Port 80 redirects everything, including `/.well-known/acme-challenge/`. HTTP-01 renewal (certbot's default) will fail. Issuance is out of A1's scope, but this belongs on the deployment list next to the existing "key readable by user 101" note.
- **Fix:** Add to TASKS.md Follow-ups ("Production deployment").

### 13. Minor (nits)
- `frontend/eslint.config.js:10`: `readdirSync('src/features')` is relative to the process's working directory, so ESLint run from the repo root (e.g. the VS Code ESLint extension) fails to load the config. Use `path.join(import.meta.dirname, 'src/features')`.
- `backend/src/test/java/com/ncm/IntegrationTest.java:39,59`: `../docker/...` paths depend on the working directory. They work under Maven, but fail when a test runs from an IDE with the repo root as working directory.
- `frontend/tsconfig.json:8`: Node types (`"node"`) apply to browser code in `src/` too, so `process` or `Buffer` would type-check there. Consider a separate tsconfig for config/e2e files.
- `frontend/src/testing/` isn't in the ARCHITECTURE §9.1 layout. Either add it to §9.1 or move the helper to `lib/`.
- `ArchitectureTest.noLombokSuperBuilder` flags any class whose name ends in `BuilderImpl`, including a hand-written one. Acceptable, but worth a comment.
- Commit messages use `A1:` and don't name the task (`T3`, …). CLAUDE.md asks for the roadmap code (`A1.1` / `A1.2`). Naming the task would make `git revert` targets easier to find.

---

## Documentation notes

You said you're already fixing documentation. These are listed only so nothing is missed:

- `docs/decisions/` is named in CLAUDE.md's document map and ARCHITECTURE §2, but doesn't exist. Decisions went into spec §7 instead (commit `1719c1c` is titled "record decision" but changes only the spec, TASKS and PROGRESS).
- CLAUDE.md says to write questions "in `PROGRESS.md` under 'Needs owner'". That section is in `TASKS.md`.
- ARCHITECTURE §10 says JUnit 5. The build uses JUnit 6 (Spring Boot 4.2, `archunit-junit6`).
- ARCHITECTURE §12 doesn't describe the `migrate` step or the rule that the running app never holds the `ncm_migrator` password. Spec §3.2's body still says Spring uses `ncm_migrator` for Flyway and allows a "single baseline migration" (V2 exists). Both are recorded only in §7.
- Spec AC12 says PostGIS "is enabled by the Flyway baseline migration". §3.2 and AC15 say the init script creates it (and it must, as superuser). V1 is effectively only a check.
- Spec: AC14 is listed after AC17. Status is still `specced`.
- Spec §3.7 and the nginx comment say `/ws` is "used from A2". Real-time is A4.4 (Console Live Updates) in the ROADMAP.
- ARCHITECTURE §12 says `/actuator/health` is "exposed publicly". nginx proxies only `/api/`, so health is reachable only inside the Docker network. That's probably the better choice, but the doc should say so.
- ARCHITECTURE §8.1 says GitHub secret scanning and push protection are enabled. That's an owner action after the first push and isn't on the TASKS.md "Needs owner" list.
- ARCHITECTURE §9.5 says every token is "defined once for Day mode and once for Night mode". `tokens.css` puts theme-independent tokens (spacing, sizes) in `:root`. That's sensible, but the doc should match.
- ARCHITECTURE §11's list of what `verify` runs leaves out Stylelint.
- ROADMAP: the M.A4 table has a duplicated separator row; M.A3 skips A3.3.

---

## Checked and fine

- Thin controller, service, record DTO in `dto/`; constructor injection; spec-referencing Javadoc. A good template.
- ArchUnit rules cover every §4.4 rule ArchUnit can express. `allowEmptyShould` is fully removed.
- Database roles and privileges: `ncm_app` has no DDL and no access to Flyway history, and is tested both ways. The DB network is internal; only nginx publishes ports.
- No secrets in the repo. Passwords are random per test run. gitleaks runs in the hook and in CI and blocks the commit when Docker is down.
- nginx: HTTPS redirect goes to the configured domain (not `$host`, so no open redirect); HTTP/2; correct cache headers; CSP and security headers; HSTS in prod only.
- Containers run as non-root, with all capabilities dropped, `no-new-privileges`, and a read-only backend filesystem. npm `ignore-scripts`.
- CI: `contents: read`, `persist-credentials: false`, SHA-pinned actions, full-history gitleaks scan.
