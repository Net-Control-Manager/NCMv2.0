# Review: sprint/A1.3_2026-12-28 (A1.3 Email Service)

**Reviewed:** 2026-12-28, `git diff develop...sprint/A1.3_2026-12-28` (18 commits, up to `4413fa2`)
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/specs/M.A1/A1.3-email-service.md`, decisions 0002 and 0003

## Summary

The sprint is in good shape and has no merge blocker. `./mvnw verify` passes in this review (128 backend and 6 frontend tests), and the working tree stayed clean, so the committed API client is current. The Playwright tests and the Docker stack were not re-run; PROGRESS.md records both as passing. No real email has ever been sent through SMTP2Go.

Nothing in the app calls the email service yet, so no finding affects a user today. Fix findings 1–4 before A2.1/A2.2 build on this code. The findings come from reading the code; none was reproduced with a failing test.

## Findings (most serious first)

### 1. (Medium) The email log can store a code or link that SMTP2Go quotes back
- **File:** `backend/src/main/java/com/ncm/app/service/email/Smtp2GoClient.java:41` and `:62`
- **Rule:** AC18; ARCHITECTURE §8 (codes and links are hidden in the email log)
- **Problem:** On an HTTP error, up to 1,000 characters of SMTP2Go's raw response go into `failure_reason`. The request holds the real code or link. If an error response quotes part of the request, the secret becomes readable in the log. The AC18 tests cover only successful sends. Whether SMTP2Go ever quotes the request is not confirmed.
- **Fix:** Store only the HTTP status and SMTP2Go's error code, or remove every `SecretValue` used in the email from the reason. Add an AC18 test with a failed send whose response quotes the code.

### 2. (Medium) An Admin can save a layout that breaks every email
- **File:** `backend/src/main/java/com/ncm/app/service/email/EmailTemplateService.java:74-77`
- **Rule:** AC9; spec §7.2 (the layout wraps the body through `{{{body}}}`)
- **Problem:** `updateLayout` checks only that the Mustache parses. A layout without `{{{body}}}` sends every email empty, including 2FA codes and reset links. A layout with an unknown name, such as `{{sitename}}`, makes every template send fail with `EMAIL_TEMPLATE_VALUE_MISSING`.
- **Fix:** Before saving, render both layouts with a sample subject and body. Refuse the edit if rendering fails or the body is missing or escaped in the HTML. Add a test for each case.
- **Related:** `updateTemplate` (line 58) has the same gap for one template: a misspelled value name is found only when an email is sent. Plan a fix with the A2.7 editor.

### 3. (Medium) The key audit doesn't record who made the change
- **File:** `backend/src/main/resources/db/config-migration/V2__create_external_service_keys.sql:11-15`, `ExternalServiceKeyService.java:39`
- **Rule:** spec A1.3 §7.2: the audit row holds "name, time, who"
- **Problem:** The table has only the key name and time, and `updateKey` takes no Admin. ARCHITECTURE §6 also says "key name and time", so the two documents disagree. No follow-up records the gap. It was reasonable to leave out while Admins don't exist, but the table is append-only, so rows written without an Admin can't be completed later.
- **Fix:** Add a follow-up to A2.1 build step 3: a new `config` migration with the Admin's ID, a parameter on `updateKey`, and a test. ⚠️ Owner: approve the matching change to ARCHITECTURE §6.

### 4. (Medium) Recipient addresses aren't checked for being one address
- **File:** `backend/src/main/java/com/ncm/app/service/email/OutgoingEmailRules.java:34` and `:47`
- **Rule:** spec §7.2 (checks that stop a hidden recipient being added)
- **Problem:** Only an empty list and line breaks are refused. `"me@example.org, other@example.org"` passes as one recipient. If SMTP2Go splits it (not confirmed), a second person receives the reset link. A2.2 will pass in addresses typed by users.
- **Fix:** Refuse any To, Cc or Bcc entry that isn't exactly one address, with a test. A2.2's request validation should check it too, but this is the shared last check.

### 5. (Low) A database error after a successful send loses the result
- **File:** `backend/src/main/java/com/ncm/app/service/email/EmailService.java:72` and `:117-123`
- **Rule:** AC14, AC15
- **Problem:** If `markSent` fails after SMTP2Go accepted the email, the log stays `PENDING` and the caller gets a 500, so a retry sends the email twice. In a bulk send, the remaining recipients are skipped and the caller gets no batch ID or list of what was sent. PROGRESS.md (T8) records that other errors stop a batch, but the spec doesn't.
- **Fix:** Record the behaviour in spec §7.2, including that an old `PENDING` row means "may have been sent". Before the first feature uses bulk sends, decide whether a stopped batch must report its progress.

### 6. (Low) Rendered emails print their secrets
- **File:** `backend/src/main/java/com/ncm/app/dto/email/RenderedTemplate.java:7`, `service/email/OutgoingEmail.java:12`
- **Rule:** CLAUDE.md Security (never log codes)
- **Problem:** `SecretValue` masks itself, but once rendered the code is plain text in these records, and their generated `toString()` includes it. Nothing logs them today; one debug line would.
- **Fix:** Override `toString()` on both records to leave out the sent body, as `SecretValue` does.

### 7. (Low) Every `IllegalArgumentException` is reported as a bad API key
- **File:** `backend/src/main/java/com/ncm/app/service/email/Smtp2GoClient.java:42`
- **Problem:** The catch covers building the request, sending it and reading the response. An unrelated error of this type would tell the Admin to enter the key again.
- **Fix:** Check the key's characters in `updateKey`, where the Admin sees the error at once, and narrow or remove this catch.

### 8. (Low) Documentation is out of step
- `ExternalServiceKeyService.java:22` and spec A1.3 §7.2 ("2FA re-up prep") say A2.7 adds the Admin check to the keys service. It moved to A2.1.
- `TASKS.md:27-90`: the "Handoff workplan" is finished work, and line 79 still says "keys endpoint → A2.7". Drop it from the next sprint's TASKS.md, but carry over "Needs owner" and "Follow-ups".

## Acceptance criteria

AC3–AC18 have named tests. For AC1, `ArchitectureTest` passes and PROGRESS.md records the proof that it fails on violations. For AC2, tests cover the migrations of both databases; that the `migrate` container runs only Flyway and exits is a recorded Docker proof, not an automated test.

## Before merging or deploying

- **Merge:** confirm CI is green after the push. Two commits (`1da9048`, `4413fa2`) hold A2 planning documents, so the merge brings those in too.
- **Deploy:** add the four new `NCM_CONFIG_*` variables to the server's `.env`, and keep a copy of `NCM_CONFIG_ENCRYPTION_KEY` in the password manager.
- **First sprint that can enter the keys:** send one real email with an attachment (already in Follow-ups).

## Checked and fine

- Layer rules match ARCHITECTURE §4.4. Narrowing the "never return model types" rule to public classes is owner approved.
- AES-256-GCM: a new random nonce for each write, the key name bound to the value, and no key text in error messages.
- `ncm_app` can't connect to `ncm_config`, the audit table is append-only for the app, and the running app has no migrator password.
- `EmailService` refuses to run inside a transaction, and the HTTP client never follows redirects with the API key.
- Template values are escaped in HTML and read only as map keys. Syslog lines carry no address, subject or failure reason.
- The new dependency (`spring-boot-starter-mustache`) and the ARCHITECTURE changes have recorded owner approval.

---

# Earlier review

## Review: sprint/2026-12-16 (A1.1 Docker Architecture, A1.2 Project Architecture)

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
