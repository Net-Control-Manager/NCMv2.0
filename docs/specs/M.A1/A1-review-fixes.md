# Spec: A1 review fixes

**Status:** done  **Milestone:** M.A1  **Last updated:** 2026-12-18
**Source:** `REVIEW.md` (review of `sprint/2026-12-16`, 2026-12-18)
**Branch:** keep working on `sprint/2026-12-16`; it hasn't been merged yet.

## 1. Purpose
Fix the issues the A1 review found before the sprint branch is merged. Most of them are traps in template code that every later feature copies, or in the deployment flow. No new NCM features.

**For this session, this file replaces the ROADMAP "Current Focus".** Read it the way you read any spec: it wins over your judgment, and everything in CLAUDE.md still applies.

## 2. Scope

**In scope:** the tasks in §5, in order.

**Out of scope, don't touch:**
- Anything under `docs/` (ARCHITECTURE, PRODUCT, DOMAIN, ROADMAP, specs including `A1-foundation.md` §7) and `README.md`. The owner is handling documentation separately. Record any decision you make in `PROGRESS.md`, not in a spec.
- REVIEW.md finding 8 (frontend lint dependencies). The owner approved them and will record that.
- Rewriting earlier commits. History on the sprint branch stays as it is.

## 3. Owner decisions already made
- **D1. Logging unexpected errors (review finding 2):** full detail in `dev` only. Every other profile, and a run with no profile, logs no exception messages. See R2.
- **D2. Lint dependencies (finding 8):** approved. No action.
- **D3. The `migrate` service (finding 4):** the owner wants your analysis first. Prove the problem, explain it, and propose options. **Don't build a fix.** See R12.

## 4. Rules for this work
- One task = one commit. Message: `<code>: R<n> <what changed>`, where `<code>` is `A1.1` for Docker/CI tasks and `A1.2` for project-architecture tasks (each task names its code). Example: `A1.2: R1 map optimistic-lock failures to 409`.
- Add these tasks to `TASKS.md` under a new heading `## Review fixes (spec A1-review-fixes)` as your first change (commit it with R1), and tick each one off as you finish it.
- Tests are named after this spec's acceptance criteria, e.g. `R1_optimisticLockFailureBecomes409`.
- "Prove" means the same as in A1 R4: break it on purpose, show the failure, remove the breakage, and record it in `PROGRESS.md`. Never commit the breakage.
- Each task must leave `./mvnw verify` green. Tasks that touch Docker, nginx or e2e must also pass `docker compose up -d --build --wait` followed by `cd frontend && npm run e2e`.
- No new dependency (Maven, npm, Docker image or GitHub Action) unless the task says so. If one seems necessary, stop and ask (CLAUDE.md).

---

## 5. Tasks

### R1. Map optimistic-lock failures to HTTP 409 (`A1.2`)
**Why:** `GlobalExceptionHandler`'s catch-all turns every unhandled exception into a 500. When the first `@Version` entity arrives, a version conflict would return 500, but ARCHITECTURE §4.8 requires 409.

**Change:**
- `backend/src/main/java/com/ncm/common/GlobalExceptionHandler.java`: add a handler for `org.springframework.dao.OptimisticLockingFailureException` (already on the classpath through `spring-boot-starter-data-jpa`). It returns a 409 Problem Details with `code` = `CONFLICT`, the same code `ConflictException` uses. Use a fixed `detail` along the lines of "Someone else changed this first. Reload and try again." **Don't** pass on the exception's message, because it names entity classes and IDs.
- Reuse the existing private `problem(...)` helper.

**Acceptance criteria:**
- R1-AC1. A controller that throws `OptimisticLockingFailureException` (or `ObjectOptimisticLockingFailureException`) gets 409, `application/problem+json`, `code` = `CONFLICT`, and the fixed detail. Test: `R1_optimisticLockFailureBecomes409` in `GlobalExceptionHandlerTest` (add a path to its `FailingController`).
- R1-AC2. The response body doesn't contain the exception's own message.

### R2. Stop logging exception messages outside `dev`, and return an error ID (`A1.2`)
**Why:** the catch-all calls `log.error("Unexpected error", exception)`, which writes the message of every exception in the cause chain. Database errors include row values (e.g. `Key (email)=(someone@example.com) already exists`), which breaks "never log personal data" (CLAUDE.md Security). Owner decision D1.

**Change:**
- Add a boolean setting `ncm.errors.log-exception-messages`. It is **false** when not set. Create `backend/src/main/resources/application-dev.yml` that sets it to `true`. Nothing else turns it on (`test` and `prod` stay false).
- In the catch-all handler:
  - Generate an error ID (random UUID) for each unexpected error.
  - Add it to the 500 Problem Details as the property `errorId`, in every profile. `detail` stays "An unexpected error occurred."
  - When the setting is **true**: log as now, with the error ID added to the log message.
  - When the setting is **false**: log the error ID, the class name of each exception in the cause chain, and the stack frames (`StackTraceElement.toString()` holds no messages). **Never call `getMessage()` / `getLocalizedMessage()`, and never pass the throwable itself to the logger**, because Logback and the ECS formatter print messages for it.
- Keep each method short (CLAUDE.md limits). If formatting the cause chain takes more than a few lines, put it in a small package-private class in `common` with one job, for example `ExceptionSummary`.
- `GlobalExceptionHandler` will need the setting injected. Use constructor injection (ARCHITECTURE §4.5). Update `GlobalExceptionHandlerTest` to build the handler both ways.

**Acceptance criteria:**
- R2-AC1. An unexpected error returns 500 with an `errorId` property, and the same ID appears in the log. Test: `R2_unexpectedErrorReturnsErrorIdThatIsLogged`.
- R2-AC2. With the setting false: the log contains the error ID and the class names (`IllegalStateException` and its cause's class), and contains **neither** the exception's message **nor** its cause's message. Make the test throw an exception with a cause, both with distinctive messages. Test: `R2_logOmitsExceptionMessagesByDefault`. Use `OutputCaptureExtension` from spring-boot-test (already available).
- R2-AC3. With the setting true, the log contains the full exception, messages included. Test: `R2_devLogsFullException`.
- R2-AC4. The `test` profile leaves the setting false. Show this in an integration test, or by `R2_logOmitsExceptionMessagesByDefault` running with the real profile config.
- Prove: run the jar with `prod` and trigger an error (temporary throwing endpoint, not committed). The JSON log line has no message text. Record it in PROGRESS.md.

### R3. CI fails when the committed API client is out of date (`A1.1`)
**Why:** `./mvnw verify` regenerates `frontend/src/api/` before compiling, so CI checks the *fresh* client. `docker/frontend.Dockerfile` builds from the *committed* client. If someone changes an endpoint and forgets to commit the regenerated files, CI passes but the shipped image uses the old API.

**Change:**
- `.github/workflows/ci.yml`: right after the `Verify` step, add a step that fails if anything under `frontend/src/api` differs from the commit, **including new untracked files**. `git diff --exit-code` misses untracked files, so use `git status --porcelain -- frontend/src/api` and fail if the output is not empty. Print the changed files and a one-line hint: "Run ./mvnw verify and commit frontend/src/api."

**Acceptance criteria:**
- R3-AC1. Prove locally: change a field name in `SystemInfoResponse` (and the frontend use of it, so the build passes), run `./mvnw verify` without committing `src/api`, then run the exact command from the CI step. It fails and lists the changed files. Revert everything. Record it in PROGRESS.md.
- R3-AC2. On a clean tree after `./mvnw verify`, the same command succeeds.
- R3-AC3. `actionlint` still reports no problems.

### R4. A missing or stale OpenAPI document fails the frontend build (`A1.2`)
**Why:** `backend/target/openapi.json` is written by `OpenApiDocumentIntegrationTest`. With `./mvnw verify -DskipTests` or `-Dtest=…`, that test doesn't run, and the frontend silently generates its client from whatever file an earlier build left behind. The build then passes against an old API, which defeats AC11.

**Change:**
- `backend/pom.xml`: delete `target/openapi.json` at the start of every backend build, so only a test run in this build can create it. Use `maven-clean-plugin` (core Maven plugin, version managed by the Spring Boot parent, so not a new dependency): an extra execution in the `initialize` phase with `excludeDefaultDirectories` and a fileset for just that file.
- Make sure the frontend build then fails with a clear message when the file is missing. Check what `openapi-ts` prints first. If its error doesn't name the missing file, make the failure clear with the least extra code.
- Don't change how CI or the backend Dockerfile build. The Dockerfile builds only the backend module, so it's unaffected.

**Acceptance criteria:**
- R4-AC1. `./mvnw verify -DskipTests` fails in the frontend module, and the output names `openapi.json` as missing. Record the output in PROGRESS.md.
- R4-AC2. `./mvnw verify` passes, and `frontend/src/api` is unchanged afterwards.
- R4-AC3. `./mvnw -pl backend test` followed by `cd frontend && npm run generate-api` (the CLAUDE.md command) still works.

### R5. Automated test for AC9 (HTTP/2) (`A1.1`)
**Why:** AC9 was checked once by hand with curl. ARCHITECTURE §10 requires a test for every acceptance criterion, and a later nginx change could drop `http2 on;` unnoticed.

**Change:**
- `frontend/e2e/smoke.spec.ts`: add `AC9_servesHttp2`. Load `/` and assert that the page was delivered over HTTP/2, e.g. `performance.getEntriesByType('navigation')[0].nextHopProtocol` is `'h2'`. Keep it type-safe under the strict ESLint config, without `any` and without a lint-disable comment.

**Acceptance criteria:**
- R5-AC1. `npm run e2e` passes against the running stack.
- R5-AC2. Prove: remove `http2 on;` from `docker/nginx/ncm.conf.template`, rebuild nginx (`docker compose up -d --build --wait`), and see `AC9_servesHttp2` fail. Restore the line. Record it in PROGRESS.md.

### R6. Pin every container image by digest (`A1.1`)
**Why:** the GitHub Actions are pinned to exact commits because a tag can be moved, but every Docker image is pinned only by tag. The gitleaks image matters most: it receives every staged diff on developer machines and mounts the whole repository in CI.

**Change:** add `@sha256:<digest>` after the existing tag, keeping the tag for readability, in:
- `docker-compose.yml`: `postgis/postgis:18-3.7`
- `docker/backend.Dockerfile`: both `eclipse-temurin` images
- `docker/frontend.Dockerfile`: `node` and `nginxinc/nginx-unprivileged`
- `.githooks/pre-commit` and `.github/workflows/ci.yml`: `zricethezav/gitleaks:v8.30.1`, with **the same digest in both**

Get each digest with `docker buildx imagetools inspect <image:tag>`. Use the **multi-platform index digest** (the top-level `Digest:`), not a single platform's digest, so Windows, ARM and CI machines all resolve the image. Contacting Docker Hub is allowed; contacting GitHub is not.

`IntegrationTest` reads the postgres image name from `docker-compose.yml`. Confirm that `DockerImageName.parse(...)` still works with a digest and that `asCompatibleSubstituteFor("postgres")` is still accepted.

**Acceptance criteria:**
- R6-AC1. No `FROM`, `image:` or `docker run` image reference in the repo lacks `@sha256:`. Show the search command and its empty result in PROGRESS.md.
- R6-AC2. `./mvnw verify` passes (Testcontainers starts the pinned postgis image).
- R6-AC3. `docker compose up -d --build --wait` and `npm run e2e` pass.
- R6-AC4. The pre-commit hook still scans: repeat the AC6 proof with a fake key in a scratch clone.
- R6-AC5. `actionlint` reports no problems.

### R7. Ban Lombok's `@Jacksonized` if it isn't banned already (`A1.2`)
**Why:** ARCHITECTURE §4.7 bans every Lombok annotation outside the allowed list. `@Jacksonized` (`lombok.extern.jackson`) has its own `lombok.jacksonized.flagUsage` key, so `lombok.experimental.flagUsage` probably doesn't cover it. It works with the allowed `@Builder`, so it would compile today.

**Change:**
- First check: in a scratch class (not committed), put `@Builder @Jacksonized` on a non-entity class and compile.
- If it compiles, add `lombok.jacksonized.flagUsage = error` to `backend/lombok.config` and repeat the check to show the compile now fails.
- If it already fails, change nothing and record the evidence. This task then has no commit; tick it off in the R8 commit.
- While you're there, check the rest of the ban list against Lombok 1.18.48's documented `flagUsage` keys, and add any key for an annotation that isn't on the §4.7 allowed list.

**Acceptance criteria:**
- R7-AC1. A class using `@Jacksonized` fails `./mvnw verify` with the Lombok "flagged" message. Record the proof in PROGRESS.md.
- R7-AC2. A class using the five allowed annotations still compiles (repeat the T3 positive check).

### R8. Stylelint: component CSS may not define custom properties (`A1.2`)
**Why:** the fixed-length rule checks only `margin`, `padding`, `gap`, `font`, `border-radius` and `box-shadow`. A `.module.css` file can declare `--gap: 4px;` and then use `gap: var(--gap)`, which passes. Tokens belong only in `tokens.css` (ARCHITECTURE §9.5).

**Change:**
- `frontend/stylelint.config.js`: in the existing `**/*.module.css` override, forbid declaring custom properties (e.g. `property-disallowed-list: ['/^--/']`). `tokens.css` and `base.css` aren't modules, so they're unaffected. Confirm that.

**Acceptance criteria:**
- R8-AC1. Prove: a `.module.css` declaring `--gap: 4px;` fails `./mvnw verify` naming the rule. Remove it and record the proof.
- R8-AC2. Using a token (`gap: var(--space-2)`) in a module still passes, and `tokens.css` still passes.

### R9. ESLint config works from any working directory (`A1.2`)
**Why:** `frontend/eslint.config.js` calls `readdirSync('src/features')`, and the `import-x/no-restricted-paths` zones (`./src/features/...`) are resolved against the process's working directory. Run from the repo root (e.g. by the VS Code ESLint extension), the config fails to load, or the AC5 rule quietly checks nothing.

**Change:**
- Build the features path from `import.meta.dirname`.
- Give `import-x/no-restricted-paths` a `basePath` of `import.meta.dirname`, so the zones are resolved from the frontend folder.

**Acceptance criteria:**
- R9-AC1. Prove AC5 from **both** working directories: put a cross-feature import in place, then run ESLint once from `frontend/` and once from the repo root, pointing at `frontend/eslint.config.js` and the frontend sources. Both fail with the AC5 message. Remove the import and record it.
- R9-AC2. `./mvnw verify` passes.

### R10. Keep Node-only types out of browser code (`A1.2`)
**Why:** `frontend/tsconfig.json` includes the `node` types for everything, including `src/`. Browser code can then use `process`, `Buffer` and similar without a type error and fail only at runtime.

**Change:**
- Split the TypeScript config the way Vite's standard `react-ts` template does: a solution `tsconfig.json` that references `tsconfig.app.json` (`src/`, types `vite/client` only) and `tsconfig.node.json` (config files and `e2e/`, types `node`).
- Update the `build` script to `tsc -b && vite build`. Make sure ESLint's `projectService` still resolves every file, and that `strictTypeChecked` keeps working.
- Keep every existing compiler option (`strict`, `noUncheckedIndexedAccess`, etc.) in both configs.

**Acceptance criteria:**
- R10-AC1. Prove: `process.env` in a file under `src/` fails `./mvnw verify` with a type error. Remove it and record it.
- R10-AC2. `vite.config.ts`, `playwright.config.ts`, `eslint.config.js` and `e2e/` still type-check and lint. `./mvnw verify` and `npm run e2e` pass.
- If this takes more than three attempts, follow CLAUDE.md "When stuck": revert, log it and move on. It's the lowest-value task in this spec.

### R11. Integration tests find their files regardless of working directory (`A1.2`), only if the problem reproduces
**Why:** `IntegrationTest` uses `../docker/postgres/init` and `../docker-compose.yml`, relative to the working directory. That works under Maven, where the working directory is `backend/`. It may fail when a test runs from an IDE whose working directory is the repo root.

**Change:**
- **First reproduce it.** Run one integration test with the repo root as working directory: the VS Code Java test runner, or Surefire with a different `workingDirectory`.
- If it doesn't fail, change nothing, record "not reproducible" with what you tried, and tick the task off in the next commit.
- If it fails, resolve both paths from a single place that doesn't depend on the working directory, with the simplest code that works (e.g. a Surefire `systemPropertyVariables` entry holding `${project.basedir}`). Reuse it for both paths.

**Acceptance criteria:**
- R11-AC1. An integration test passes when started from the repo root and from `backend/`. Record both.

### R12. Investigate the `migrate` service (`A1.1`): analysis only, no fix
**Why (in plain terms, for you to check and then explain back to the owner):** the `migrate` container starts the *entire* backend application, with the web server off, just to run Flyway. Then it is expected to exit, and the real `backend` starts only after `migrate` has exited successfully. Today nothing in the app keeps it running, so it exits. Once a feature adds a scheduled job (FCC sync and weather polling are planned, ARCHITECTURE §12), the scheduler's threads keep the process alive. `migrate` would then never exit, and the backend would never start. Startup work such as an import or a call to an outside service would also run inside the migration step, using the one role that can change the database schema.

**Do:**
1. **Prove or disprove it.** Add a throwaway `@EnableScheduling` and a trivial `@Scheduled` bean (not committed), then run `docker compose up -d --build --wait`. Record what happens to `migrate` and `backend`, with `docker compose ps` output. Remove the throwaway code and restore the stack.
2. If the problem is real, write a question for the owner in `TASKS.md` → "Needs owner", **in plain, non-technical language** (the owner said they didn't follow the original description). It should cover:
   - what breaks and when, in one or two sentences;
   - the options. At least: (a) a `migrate` Spring profile that turns off scheduling and startup runners and exits right after Flyway (same image, Flyway version stays managed by Spring Boot); (b) the official Flyway image running `db/migration` directly (no app code runs with the migrator password, but it's an extra image whose Flyway version must be kept in step with Spring Boot's). Add any other option your investigation turns up;
   - for each option: what changes, what it costs, and the security effect;
   - your recommendation, and why.
3. Add a TASKS.md follow-up: "Resolve the migrate-service question before the first `@Scheduled` job or startup runner is added."
4. If the problem does **not** reproduce, record exactly what you tried and why it didn't hang, and add a "Needs owner" note saying the finding can be closed.

**Acceptance criteria:**
- R12-AC1. PROGRESS.md has the reproduction steps and their result.
- R12-AC2. TASKS.md has the owner question (or the close-out note) and the follow-up.
- R12-AC3. No production code or Compose change is committed for this task. Commit only TASKS.md and PROGRESS.md.

### R13. Move open follow-ups into TASKS.md (`A1.2`)
**Why:** several open items were written only in PROGRESS.md entries. Sessions start from TASKS.md, so they'd be lost.

**Change:** add each of these to `TASKS.md` → "Follow-ups", one line each, naming the feature or trigger that should pick it up:
- **A2.1 (Spring Security):** the catch-all in `GlobalExceptionHandler` will also catch Spring Security's `AccessDeniedException` and `AuthenticationException` and return 500. When Security is added, let them through to Spring Security (or map them to 403/401 with codes), with a test for each.
- Remove the npm `overrides` block in `frontend/package.json` once `@hey-api/openapi-ts` ships patched `cross-spawn`, `semver` and `js-yaml`. Dependabot won't update overrides.
- The gitleaks image version **and digest** (after R6) are set by hand in `.githooks/pre-commit` and `.github/workflows/ci.yml`. Dependabot doesn't update them. Keep them identical.
- The Node version is set in **three** places: `frontend/pom.xml`, `.github/workflows/ci.yml` and `docker/frontend.Dockerfile`. Dependabot updates only the Dockerfile, so update the other two by hand in the same PR.
- First feature that stores a location: add `hibernate-spatial`.
- First request body: add `spring-boot-starter-validation`.
- Each review: check what ArchUnit can't. Entities and repositories are package-private, `@Setter` is used only on entities, and `@Builder` is never used on entities.
- Production deployment: nginx's port-80 server must serve `/.well-known/acme-challenge/` instead of redirecting it, or Let's Encrypt renewal fails.
- Anything new from R1–R12 that belongs here.

**Acceptance criteria:**
- R13-AC1. Every item above is in TASKS.md "Follow-ups". No item is still only in PROGRESS.md.

---

## 6. Definition of done for this spec
- Every task R1–R13 is ticked off in TASKS.md, or listed under "Blocked" with a reason.
- `./mvnw verify` passes. The Docker stack starts, and `npm run e2e` passes (it now includes AC9).
- Every acceptance criterion above has a named test or a recorded proof in PROGRESS.md.
- No file under `docs/`, and not `README.md`, was changed.
- PROGRESS.md ends with a summary: tasks done, tasks blocked, the R12 result, and anything marked ⚠️ for the owner.

## 7. Decisions made during build
Moved here from PROGRESS.md on 2026-12-18, when the owner asked for the docs to be closed out.
- R2 (D1): the setting is `ncm.errors.log-exception-messages`, true only in the new `application-dev.yml`. With it off, `common/ExceptionSummary` writes the class names and stack frames, never messages. Every 500 carries an `errorId`. ARCHITECTURE §5.3, §8 and §12 updated.
- R4: openapi-ts 0.99.0 only warns about a missing input and still succeeds, so `frontend/openapi-ts.config.ts` checks that the file exists and throws a clear error.
- R6: the two locally built images (`ncm-backend`, `ncm-nginx`) have no digest; their base images are pinned.
- R7: `@Jacksonized` was already banned as an experimental feature. All ten experimental features with their own `flagUsage` key are now also banned by that key, so a ban stays if Lombok promotes the feature.
- R9: besides the spec's changes, the ESLint ignore list needed `basePath` too; without it the root run linted the generated `src/api`.
- R10: `vitest.setup.ts` is in the app config, because it brings the jest-dom matcher types the tests in `src/` use.
- R11: instead of the spec's example (a Surefire property), `IntegrationTest` searches up from the working directory for `docker-compose.yml`, because IDE test runners don't read Surefire settings.
- R12 / Q4: the problem is real. Owner approved option C on 2026-12-18: a migration-only entry point that runs only Flyway (decision 0002). Not built yet; it must land before the first `@Scheduled` job or startup runner.
