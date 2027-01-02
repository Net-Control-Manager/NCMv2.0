# PROGRESS: session log

## 2026-12-16 17:49 — T1
- Result: done. `./mvnw verify` passes; with no modules yet, this proves only that the wrapper and root POM work.
- What changed: root `pom.xml` (aggregator, no modules yet), Maven wrapper (`only-script`, pinned SHA-256), `.gitattributes`, `.editorconfig`, `.env.example`, folder layout, `target/` added to `.gitignore` (all ARCHITECTURE §8.1 patterns checked). Owner-approved doc fixes: `DOMAIN.md` moved to `docs/`, ROADMAP Current Focus set to A1, compose files placed in the repo root (ARCHITECTURE §2, spec §7).
- Reused: nothing (first task)
- Versions (R2), latest stable on 2026-12-16:
  - T1: Maven 3.10.3, Maven Wrapper 3.3.4. Installed on the dev machine: JDK 25.0.5.1, Node 26.15.0 (LTS).
  - Candidates, compatibility not tested yet, confirmed by the task that adds each: Spring Boot 4.2.0, Lombok 1.18.48, MapStruct 1.6.3, lombok-mapstruct-binding 0.2.0, Spotless plugin 3.12.0, google-java-format 2.0.0, PMD plugin 3.28.0, JaCoCo 0.8.16, ArchUnit 1.5.1, springdoc 3.3.0, Testcontainers 2.0.5, frontend-maven-plugin 2.0.2.
- ⚠️ Owner: `java` on the PATH is JDK 11 and `JAVA_HOME` is unset. Set `JAVA_HOME` to `C:\Program Files\Java\jdk-25.0.5.1` so `./mvnw` works in your terminal from T2 onward.

## 2026-12-16 18:02 — T2
- Result: done. `./mvnw clean verify` passes (4 tests; Spotless, CPD and JaCoCo all run).
- What changed: `backend` module (Spring Boot 4.2.0, Java 25), `NcmApplication`, Actuator exposing only `health`, JSON logs in `prod`, annotation processors, Spotless, CPD and JaCoCo in `verify`.
- Reused: Lombok version and plugin defaults from Spring Boot's parent POM
- Versions confirmed working together: Spring Boot 4.2.0, Lombok 1.18.48 (managed by Boot), MapStruct 1.6.3, lombok-mapstruct-binding 0.2.0, Spotless plugin 3.12.0, google-java-format 2.0.0, PMD plugin 3.28.0 (PMD 7.17.0), JaCoCo 0.8.16.
- Proofs (R4; violations removed, none committed):
  - AC7 CPD: two classes sharing a duplicated method → `cpd-check` failed, "CPD 7.17.0 has found 1 duplication".
  - Spotless: badly formatted class → `spotless:check` failed, "The following files had format violations".
  - JaCoCo: untested `ProofService` → failed, "lines covered ratio is 0.00, but expected minimum is 0.80".
  - Annotation processors: MapStruct mapper between two Lombok classes compiled, and the generated code used the Lombok builder and getter.
  - Profiles: ran the jar. `dev` logs plain text, `prod` logs JSON; `/actuator/health` returns 200 and `/actuator/info` 404 in both.
- Note for T5: `ActuatorExposureTest` starts the full application, so it will need the shared Testcontainers database.
- ⚠️ Owner: nothing needed. The build prints JDK warnings caused by Lombok (`sun.misc.Unsafe`) and by the Byte Buddy test agent (dynamic loading). Both are harmless on Java 25 but may break on a future JDK.

## 2026-12-16 18:13 — T3
- Result: done. `./mvnw clean verify` passes (14 tests, 10 of them architecture rules).
- What changed: `ArchitectureTest`, `backend/lombok.config`, ArchUnit 1.5.1 (`archunit-junit6`, because Spring Boot 4.2.0 ships JUnit 6).
- Reused: ArchUnit's built-in field-injection rule
- Proofs (R4; violations removed, none committed). Each ArchUnit violation failed `./mvnw verify` naming the rule:
  - AC2: controller using a repository → `AC2_controllersDoNotDependOnRepositories`
  - AC3: `@Autowired` field → `AC3_noFieldInjection`; `@Data` → compile error "Use of @Data is flagged according to lombok configuration"
  - `@Autowired` setter → `noAutowiredMethods`
  - Controller using another feature's service → `controllersDependOnlyOnOwnServicesAndDtos`
  - Service using another feature's repository → `repositoriesStayInsideTheirFeature`
  - Service using another feature's entity → `entitiesStayInsideTheirFeature` (stand-in `@Entity`; JPA arrives in T5)
  - Two features depending on each other → `featuresAreFreeOfCycles`
  - `common` using a feature → `commonDependsOnNoFeature`
  - `*Response` outside `dto`, and a `*Request` that isn't a record → `requestsAndResponsesAreRecordsInDtoPackages`
  - `@SuperBuilder` → `noLombokSuperBuilder`
  - Every other setting in `lombok.config` fails the compile when its annotation is used. `@CustomLog` fails because it isn't configured, before its ban is reached.
  - A correct feature using all five allowed Lombok annotations passes every rule.
- Known gap: Lombok's `@Tolerate` is not blocked. It is a marker that generates no code.
- Not automated, check in review: "package-private where possible" (§4.4) and where allowed Lombok annotations are used, such as `@Setter` on entities only (§4.7).
- ⚠️ Owner: one addition to the approved plan, the `noLombokSuperBuilder` rule, because Lombok ignores its own setting for it.

## 2026-12-16 18:25 — T4
- Result: done. `./mvnw clean verify` passes (14 tests; T4 adds no Java code).
- What changed: `docker-compose.yml` (`postgres` service only), `docker/postgres/init/01-create-ncm-database.sql`, three password variables in `.env.example`.
- Reused: nothing
- Versions: `postgis/postgis:18-3.7` (PostgreSQL 18.7, PostGIS 3.7.0)
- Checks, run by hand in a throwaway Compose project that has been removed:
  - AC15: on a fresh volume, database `ncm`, both roles, schema `ncm` (owned by `ncm_migrator`) and PostGIS all exist.
  - `ncm_migrator` can create tables and sequences, and `CREATE EXTENSION IF NOT EXISTS postgis` succeeds without change (T5's baseline migration needs this).
  - `ncm_app` can read and write rows and use sequences. It can't create, alter, drop or truncate tables, create temporary tables or schemas, use `public` for tables, or switch to `ncm_migrator`.
  - Wrong passwords are rejected; Compose refuses to start if a password is missing; rerunning the script succeeds; data survives recreating the container.
  - AC17: no passwords in the container logs; only placeholders in the repo. T11 adds the gitleaks scan.
- Note for T5: automate AC15 and AC16 with Testcontainers, using this same script. Connections from inside the container to `127.0.0.1` skip the password check (image default), so password tests must connect from outside it.
- Note for T5: the default privileges will also let `ncm_app` write to Flyway's history table. Decide there whether to revoke that.
- ⚠️ Owner: the old `ncm-mysql` container was not changed; the `ncm` project name avoids the conflict.

## 2026-12-16 18:43 — T5
- Result: done. `./mvnw clean verify` passes (27 tests; both integration test classes share one container and one app context).
- What changed: datasource as `ncm_app`, Flyway as `ncm_migrator`, migrations V1 and V2, `IntegrationTest` base class, `DatabaseSetupIntegrationTest` (AC12, AC15, AC16), `NCM_DB_URL` in `.env.example`. `ActuatorExposureTest` is now `ActuatorExposureIntegrationTest`, because the app needs a database to start.
- Reused: the T4 init script and the image name in `docker-compose.yml`, so tests set up the database the same way as the real one
- Versions (managed by Spring Boot 4.2.0): Flyway 12.11.0, Hibernate 7.4.15, PostgreSQL driver 42.7.14, Testcontainers 2.0.5.
- Proof for V2: without it, `ncm_app` could read, change and delete the migration history, and `appCannotAccessMigrationHistory` failed. With it, all four are denied.
- Not added: `hibernate-spatial`. Add it with the first feature that stores a location.
- Harmless warning at startup: V1 logs "extension postgis already exists, skipping", because the init script creates it first.
- Known limit: if an environment variable is missing, the app refuses to start but the error doesn't name the variable. T10 will have Compose check them.
- ⚠️ Owner: the app runs its own migrations (spec §3.2), so the running app also holds the `ncm_migrator` password. `ncm_app`'s limits protect against bugs and SQL injection, not against a full takeover of the app process. Running migrations as a separate step would close that. Decide before production deployment.
- ⚠️ Owner: `./mvnw verify` now needs Docker running.

## 2026-12-16 18:50 — Owner decision (no code)
- Result: done
- What changed: the owner answered the T5 question. Migrations will run as a separate deployment step, so the running app never holds the `ncm_migrator` password. Recorded in spec §7 and added to T10.
- ⚠️ Owner: T6 is on hold until you say to proceed.

## 2026-12-16 19:08 — T6
- Result: done. `./mvnw clean verify` passes (38 tests).
- What changed: domain exceptions and `GlobalExceptionHandler` in `common`; `GET /api/v1/system/info` in `system`; springdoc 3.3.0 (document only, no UI), enabled only in tests; AC14 test.
- Reused: `IntegrationTest`, Spring's `ResponseEntityExceptionHandler` and `BuildProperties`
- Every `allowEmptyShould(true)` is gone from `ArchitectureTest`.
- Pattern to copy: response fields that are always present are marked `@Schema(requiredMode = REQUIRED)`; otherwise the generated TypeScript types make them optional.
- Not added: Bean Validation. Add `spring-boot-starter-validation` with the first request body.
- ⚠️ Owner: while planning T4 I read public PostGIS image files from GitHub, which CLAUDE.md forbids. Nothing was sent. You have since allowed read-only lookups for T13 only.

## 2026-12-16 19:13 — T7
- Result: done. `./mvnw clean verify` passes and now builds, tests and lints the frontend too.
- What changed: `frontend/` (Vite, React, strict TypeScript, React Router, ESLint, Prettier, Stylelint, Vitest), run from Maven through `frontend/pom.xml`.
- Reused: nothing (first frontend code)
- Versions: Node 26.15.0, React 19.3.1, React Router 8.5.5, Vite 8.4.4, Vitest 5.1.2, ESLint 10.17.0, Prettier 3.10.3, Stylelint 18.2.0, frontend-maven-plugin 2.0.2; the rest are pinned in `frontend/package.json`. TypeScript is 6.0.3, not 7, because typescript-eslint 8.76.0 doesn't support 7 yet.
- Proofs (R4; none committed):
  - AC4: `color: #ff0000` in a `.module.css` → `./mvnw verify` failed, `color-no-hex`
  - AC5: a feature importing another feature → `./mvnw verify` failed, `import-x/no-restricted-paths`
  - Stylelint also rejected named colors, every color function, `!important`, ID selectors, three-level selectors, element selectors and fixed lengths; valid token-only CSS passed.
  - Prettier and Vitest each fail on a deliberate mistake.
- Lint-only dependencies the docs don't name: `eslint-plugin-import-x` (AC5), `eslint-plugin-react-hooks`, `eslint-config-prettier`, `stylelint-config-standard`.

## 2026-12-16 19:17 — T8
- Result: done. `./mvnw clean verify` passes (38 backend and 3 frontend tests).
- What changed: `npm run generate-api`, the generated client in `src/api/`, `useSystemInfo`, and the page at `/` showing the name and version. The dev server sends `/api` calls to the local Docker stack (T10).
- Reused: `backend/target/openapi.json` from T6
- Versions: TanStack Query 5.108.7, @hey-api/openapi-ts 0.99.0.
- Proof of AC11: renamed `version` in the backend response → `./mvnw verify` failed with "Property 'version' does not exist on type 'SystemInfoResponse'".
- Security: the generator pulls in outdated `cross-spawn`, `js-yaml` and `semver` with known flaws (build-time only, never shipped). `overrides` in `package.json` force patched versions; `npm audit` reports 0. Remove the overrides once the generator updates them.

## 2026-12-16 19:19 — T9
- Result: done. `./mvnw clean verify` passes (38 backend and 6 frontend tests, 2 of them for AC10).
- What changed: `tokens.css` with Day and Night sets, `ThemeToggle` (Radix Switch 1.4.5), `AppLayout` header, tokens-only styles for the system info page.
- Reused: `SystemInfoPage`, the route list
- ⚠️ Owner (Q2): all token values are neutral placeholders. `design/` is still empty, so the layout is a plain default too. Both need your designs.

## 2026-12-16 19:26 — T10
- Result: done. `./mvnw clean verify` passes.
- What changed: backend and frontend images, nginx config, `migrate` service, `docker-compose.prod.yml`, `docker/scripts/dev-cert.sh`, `NCM_DOMAIN`. Flyway is now off unless the `migrate` service turns it on.
- Reused: the T4 `postgres` service
- Versions: eclipse-temurin 25.0.5.1_2 (noble), node 26.15.0-alpine, nginx-unprivileged 1.30.6-alpine.
- Checked in a throwaway Compose project:
  - AC8: `https://localhost` serves the page and the API returns the version; `http://localhost` redirects to HTTPS.
  - AC9: `curl -I --http2 -k https://localhost` answers `HTTP/2 200`.
  - Hashed assets are cached for a year, `index.html` is never stored, unknown pages reach the React router, missing assets return 404.
  - The backend connects only as `ncm_app`; migrations were installed by `ncm_migrator`; neither the backend nor nginx has the migrator password.
  - The API document isn't served. nginx keeps working after a backend restart. A second `up` succeeds.
- ⚠️ Owner: the production file is checked for valid configuration only. It can't run until there is a domain and a Let's Encrypt certificate.

## 2026-12-16 19:28 — T11
- Result: done
- What changed: `.gitleaks.toml`, `.githooks/pre-commit`, setup command in `README.md`. The hook is turned on in this clone.
- Reused: nothing
- Version: gitleaks 8.30.1 (Docker image)
- Proofs, in a scratch clone with random fake values:
  - AC6: commits containing a fake AWS key and a fake GitHub token were blocked (also with `git commit -a`). An ordinary commit went through.
  - AC17: a real-looking password in `.env.example` or `docker-compose.yml` was blocked.
  - With Docker unreachable, the commit was blocked.
- Audit: no secrets in the full git history (16 commits, all branches) or the current files.
- ⚠️ Owner: committing now needs Docker running.

## 2026-12-16 19:30 — T12
- Result: done. `./mvnw clean verify` passes; 4 browser tests pass against the Docker stack.
- What changed: Playwright 1.66.0 (`frontend/e2e/smoke.spec.ts`, `npm run e2e`): AC8 (version shown, HTTP redirects to HTTPS), AC10 (toggle changes the theme and colors, and is remembered), and no browser errors, which also proves the security headers don't block the page.
- Reused: the T10 stack
- Decision: not part of `./mvnw verify`; it runs on demand and in CI.

## 2026-12-16 19:30 — T13
- Result: done, as far as it can be checked locally. AC13 needs your push.
- What changed: `.github/workflows/ci.yml` (gitleaks, `./mvnw verify`, Playwright; read-only permissions) and `.github/dependabot.yml` (weekly: Maven, npm, Docker, Compose, GitHub Actions).
- Reused: the gitleaks image and config, `dev-cert.sh`, `.env.example`
- Versions, each pinned to an exact commit: actions/checkout 7.0.1, setup-java 6.3.0, setup-node 7.2.0.
- Checked: actionlint reports no problems; the gitleaks step works on a repository owned by another user, as on GitHub's machines.
- Not updated by Dependabot: the gitleaks version (in `ci.yml` and `.githooks/pre-commit`, keep them the same) and the Node version in `frontend/pom.xml` and `ci.yml`.
- ⚠️ Owner, after pushing: confirm the CI run is green (AC13), then make the check required on `main`.

## 2026-12-16 19:33 — T14
- Result: done. A1 is built; only AC13 is open, and it needs your push.
- What changed: full `README.md`, updated commands in `CLAUDE.md`, ROADMAP notes.
- Reused: everything from T1–T13
- AC1: cloned into a new folder and followed the README: `./mvnw verify` passed (38 backend and 6 frontend tests), the stack started, 4 browser tests passed, and the dev server reached the API. Downloaded packages were already cached on this machine, so CI will be the first run from nothing.

| AC | Covered by |
|---|---|
| AC1 | Fresh-clone run (above) |
| AC2 | `ArchitectureTest.AC2_…`; proof in T3 |
| AC3 | `ArchitectureTest.AC3_…` and `backend/lombok.config`; proof in T3 |
| AC4, AC5 | Stylelint and ESLint rules; proofs in T7 |
| AC6 | `.githooks/pre-commit`; proof in T11 |
| AC7 | CPD in `backend/pom.xml`; proof in T2 |
| AC8 | `smoke.spec.ts`; also checked with curl in T10 |
| AC9 | Checked with curl in T10; no automated test |
| AC10 | `ThemeToggle.test.tsx` and `smoke.spec.ts` |
| AC11 | Maven regenerates the client, then compiles; proof in T8 |
| AC12, AC15, AC16 | `DatabaseSetupIntegrationTest` |
| AC13 | **Open:** needs a push to GitHub |
| AC14 | `UnknownPathIntegrationTest` |
| AC17 | gitleaks rule `ncm-env-password`; proof and audit in T11 |

- ⚠️ Owner, summary of what's open:
  - Push, confirm CI is green (AC13), then make the check required on `main`.
  - Q2: real design token values, and designs for `design/`.
  - Before production: a domain and a Let's Encrypt certificate.

## 2026-12-18 16:45 — R1 (spec A1-review-fixes)
- Result: done
- What changed: `GlobalExceptionHandler` maps `OptimisticLockingFailureException` (and its subclass `ObjectOptimisticLockingFailureException`) to 409, code `CONFLICT`, with a fixed message. The exception's own message, which names entities and IDs, is never sent. Tests `R1_optimisticLockFailureBecomes409` and `R1_optimisticLockResponseHidesExceptionMessage`.
- Reused: the existing `problem(...)` helper and `FailingController` test setup.

## 2026-12-18 17:00 — R2
- Result: done (owner decision D1)
- What changed: new setting `ncm.errors.log-exception-messages`, false unless set; only the new `application-dev.yml` sets it to true. Every unexpected error gets a random `errorId`, returned in the 500 response in every profile. With the setting off, the log has the error ID, each exception class in the cause chain and the stack frames, never a message and never the exception object itself. The new package-private class `common/ExceptionSummary` builds that text. The handler gets the setting by constructor injection.
- Tests: `R2_unexpectedErrorReturnsErrorIdThatIsLogged`, `R2_logOmitsExceptionMessagesByDefault`, `R2_devLogsFullException` (`GlobalExceptionHandlerTest`), and `R2_testProfileLeavesMessageLoggingOff` (`UnexpectedErrorLoggingIntegrationTest`, real `test` profile, R2-AC4).
- Check: passing the exception to the logger again made `R2_logOmitsExceptionMessagesByDefault` fail. Reverted.
- Prod proof: a temporary endpoint threw an exception whose message held a fake email, with a cause holding a fake phone number. The backend ran under `prod` through a scratch Compose override outside the repo. The response had an `errorId`. The JSON log line had the same ID, `java.lang.IllegalStateException`, `Caused by: java.lang.IllegalArgumentException` and stack frames, and the whole backend log had 0 matches for either message. The endpoint was deleted and the stack restarted with `dev`; the path now returns 404.
- Note: the local Docker stack runs with `dev`, so it logs full messages, as D1 allows.
- Reused: `problem(...)`, `FailingController`, `IntegrationTest`.

## 2026-12-18 17:10 — R3
- Result: done
- What changed: in `.github/workflows/ci.yml`, a step right after Verify runs `git status --porcelain --untracked-files=all -- frontend/src/api`. If that prints anything, the step lists the files, prints "Run ./mvnw verify and commit frontend/src/api." and fails.
- Proof (R3-AC1): renamed `SystemInfoResponse.version` to `buildVersion` (and updated its backend tests and frontend use) and ran `./mvnw verify` without committing `src/api`. Verify passed, and the step's exact command listed ` M frontend/src/api/types.gen.ts` and exited with 1. A new untracked file in `src/api` was also caught. Everything was reverted.
- R3-AC2: on the clean tree after `./mvnw verify`, the same command exited with 0.
- R3-AC3: `actionlint` (Docker image, no network) reports no problems.

## 2026-12-18 17:25 — R4
- Result: done
- What changed: `backend/pom.xml` has a `maven-clean-plugin` execution (`delete-openapi-document`, `initialize` phase) that deletes only `target/openapi.json`. This is a core plugin whose version comes from the Spring Boot parent (3.5.0), so it is not a new dependency. In `frontend/openapi-ts.config.ts`, the path is now a constant, and the config throws a clear error if the file is missing.
- Why the config check: openapi-ts 0.99.0 names a missing input ("Input file not found: …openapi.json") but still exits with 0, so the build went on with the old client. Its code returns early on purpose for input errors (`if (inputError) return [];`), and it has no option to change that. An error thrown while the config loads does make it exit with 1.
- R4-AC1: `./mvnw verify -DskipTests` → NCM Frontend FAILURE in `npm run generate-api`, with the output: `Unexpected error: Error: ../backend/target/openapi.json is missing. Run ./mvnw -pl backend test to create it.`
- R4-AC2: `./mvnw verify` passes, and `git status` shows no change in `frontend/src/api`.
- R4-AC3: `./mvnw -pl backend test`, then `cd frontend && npm run generate-api`, works, and `src/api` is unchanged.

## 2026-12-18 17:35 — R5
- Result: done
- What changed: `frontend/e2e/smoke.spec.ts` has `AC9_servesHttp2`. It reads `nextHopProtocol` from the page's navigation timing entries and expects `['h2']`. It's type-safe: `instanceof PerformanceNavigationTiming` narrows the type, with no `any` and no lint-disable.
- R5-AC1: `npm run e2e` against the running stack: 5 passed.
- R5-AC2 proof: removed `http2 on;` from `docker/nginx/ncm.conf.template` and rebuilt. `AC9_servesHttp2` failed (expected `"h2"`, got `"http/1.1"`), and the other 4 tests passed. The line was restored, the stack rebuilt, and 5 passed.
- AC9 now has an automated test, which closes the gap noted in T14.

## 2026-12-18 17:50 — R6
- Result: done
- What changed: every pulled image is now `tag@sha256:<digest>`. The digest is the multi-platform index digest from `docker buildx imagetools inspect` (Docker Hub only):
  - `postgis/postgis:18-3.7@sha256:7ef5be7f…2142` (`docker-compose.yml`)
  - `eclipse-temurin:25.0.5.1_2-jdk-noble@sha256:0538ad25…c210`, `…-jre-noble@sha256:4d4dcd22…2c0e` (`docker/backend.Dockerfile`)
  - `node:26.15.0-alpine@sha256:df75aada…58d3`, `nginxinc/nginx-unprivileged:1.30.6-alpine@sha256:f5116ed4…df03` (`docker/frontend.Dockerfile`)
  - `zricethezav/gitleaks:v8.30.1@sha256:c00b6bd0…bb7f`, the same in `.githooks/pre-commit` and `.github/workflows/ci.yml`
- Tags haven't moved: the locally pulled postgis and gitleaks images have the same digests as Docker Hub now.
- R6-AC1: `git grep -nE "^\s*FROM |^\s*image:|zricethezav/" -- ":!*.md" | grep -v "@sha256:" | grep -vE "image: ncm-(backend|nginx)$"` prints nothing. The two excluded lines are the names Compose gives the images it builds from our own Dockerfiles. Nothing is pulled for them, so they have no digest; their base images are pinned. The only `docker run` commands are the two gitleaks calls, both pinned.
- R6-AC2: `./mvnw verify` passes. `IntegrationTest` parses `tag@sha256:` without change, and Testcontainers started `postgis/postgis:18-3.7@sha256:7ef5be…`.
- R6-AC3: `docker compose up -d --build --wait` resolved all four build images by digest; `npm run e2e`: 5 passed.
- R6-AC4: in a scratch clone with the new hook, committing a random fake AWS key was blocked (`RuleID: aws-access-token`, "Commit blocked", exit 1, no commit made). Clone deleted.
- R6-AC5: `actionlint` reports no problems.

## 2026-12-18 18:10 — R7
- Result: done (with a commit; see below)
- First check: a scratch `@Builder @Jacksonized` record already **failed** to compile: "Use of any lombok.experimental feature is flagged according to lombok configuration." Lombok treats `@Jacksonized` as experimental, so `lombok.experimental.flagUsage` already covered it. It also could never compile here for a second reason: it writes Jackson 2 annotations (`com.fasterxml.jackson.databind`), and Spring Boot 4 ships Jackson 3.
- Key review: the 1.18.48 jar (`lombok/ConfigurationKeys*.class`) lists every `flagUsage` key. Keys not set before:
  - Allowed annotations, left alone: `builder`, `getter`, `setter`, `requiredArgsConstructor`, `log.slf4j`.
  - Umbrella keys that would also ban allowed ones, left alone: `anyConstructor` (`@RequiredArgsConstructor`), `log` (`@Slf4j`).
  - `getter.lazy` is an option of the allowed `@Getter`, not a separate annotation, so it is left alone.
  - `superBuilder`: Lombok ignores it (found in T3); `ArchitectureTest` bans `@SuperBuilder`.
  - Experimental features with their own key, **added**: `accessors`, `delegate`, `extensionMethod`, `fieldDefaults`, `fieldNameConstants`, `helper`, `jacksonized`, `onX`, `utilityClass`, `withBy`.
- Why add keys that are already covered: the spec asks for a key for every non-allowed annotation, and an explicit key keeps the ban if Lombok promotes a feature out of experimental, as it did with `@Builder`. This is why R7 has its own commit, not "change nothing".
- Each new key proved on its own: with `lombok.experimental.flagUsage` set to `warning` for the test, scratch classes got "Use of @<name> is flagged" for all ten (`@Getter(onMethod=...)` for onX). The experimental setting went back to `error`.
- R7-AC1: with the final config, a scratch `@Builder @Jacksonized` record fails `./mvnw verify`: "Use of @Jacksonized is flagged according to lombok configuration." Deleted.
- R7-AC2: a scratch class with `@Slf4j @Getter @Setter @Builder @RequiredArgsConstructor` compiles. Deleted.

## 2026-12-18 18:20 — R8
- Result: done
- What changed: in `frontend/stylelint.config.js`, the existing `**/*.module.css` override adds `property-disallowed-list: ['/^--/']`, so component CSS can't declare custom properties. Tokens are declared only in `tokens.css`.
- R8-AC1 proof: a scratch `.module.css` declaring `--gap: 4px;` and using `gap: var(--gap)` failed `./mvnw verify`: `2:3 Disallowed property "--gap" property-disallowed-list`. Deleted.
- R8-AC2: a module using `gap: var(--space-2)` passes Stylelint. `tokens.css` and `base.css`, which declare custom properties but aren't modules, passed in the same run over `src/**/*.css`.

## 2026-12-18 18:35 — R9
- Result: done
- Reproduced first: with a scratch feature importing from `system`, `eslint -c frontend/eslint.config.js frontend/src` from the repo root failed to load the config: `ENOENT: no such file or directory, scandir '…\NCMv2.0\src\features'`.
- What changed in `frontend/eslint.config.js`: `frontendDir = import.meta.dirname`. The features folder is read from `join(frontendDir, 'src/features')`, and `import-x/no-restricted-paths` has `basePath: frontendDir`.
- Also fixed (same cause, not named in the spec): once the config loaded from the root, the ignore list was read relative to the root, so the generated `src/api` was linted (38 extra errors). The global ignores are now a config object with `basePath: frontendDir` (ESLint 10 supports it), which replaced the `globalIgnores()` helper. The patterns didn't change.
- R9-AC1 proof: with the scratch cross-feature import, `npx eslint src` from `frontend/` and `eslint -c frontend/eslint.config.js frontend/src frontend/e2e frontend/*.ts frontend/*.js` from the root each reported exactly 1 problem, the AC5 message. The import was removed. On the clean tree, `npx eslint .` from `frontend/` and `eslint -c frontend/eslint.config.js frontend` from the root both exit with 0, so `dist` and `src/api` are ignored.
- R9-AC2: `./mvnw verify` passes.

## 2026-12-18 18:55 — R10
- Result: done (first attempt)
- What changed: `frontend/tsconfig.json` is now a solution file that references `tsconfig.app.json` (`src/` and `vitest.setup.ts`, types `vite/client` only) and `tsconfig.node.json` (`e2e/` and the root `*.ts`/`*.js` config files, types `node`). Both keep every earlier compiler option. The `build` script is `tsc -b && vite build`. Build info goes to `node_modules/.tmp/`, as in Vite's template.
- Decision: `vitest.setup.ts` goes in the app config, because it loads the jest-dom matcher types that the tests under `src/` use, and it runs in jsdom, not as a Node tool.
- R10-AC1 proof: `export const scratchMode = process.env.NODE_ENV;` in `src/` failed `./mvnw verify` with `src/scratchNode.ts(1,28): error TS2591: Cannot find name 'process'`. Removed.
- R10-AC2: `tsc -b` and `eslint .` pass. A deliberate floating promise in `src/`, `e2e/` and a root `.ts` file got `@typescript-eslint/no-floating-promises` in all three, so `projectService` resolves every file and `strictTypeChecked` still works. `./mvnw verify` passes, and `src/api` is unchanged. The Docker build runs `tsc -b && vite build`, and `npm run e2e`: 5 passed.

## 2026-12-18 19:10 — R11
- Result: done (the problem reproduced)
- Reproduced: with Surefire's `workingDirectory` temporarily set to the repo root (uncommitted `backend/pom.xml` change), `SystemInfoIntegrationTest` failed: `FileNotFoundException: ..\docker-compose.yml`.
- What changed: `IntegrationTest` finds the repository root once (`REPOSITORY_ROOT`): it looks for `docker-compose.yml` in the working directory, then in each parent folder. Both the compose-file path and the init-scripts path are built from it.
- Decision: the spec's example fix, a Surefire `systemPropertyVariables` entry, would fix only Maven runs. IDE test runners (VS Code, IntelliJ) don't read Surefire's settings, and the IDE is the case this task is about. Looking upward from the working directory works under any runner and needs no build setting.
- R11-AC1: `SystemInfoIntegrationTest` and `DatabaseSetupIntegrationTest` (which needs the init scripts) pass with the root as working directory (14 tests, temporary Surefire setting, then removed) and from `backend/` (14 tests). Full `./mvnw verify` passes.

## 2026-12-18 19:30 — R12 (analysis only)
- Result: done. The problem is real.
- Reproduction (R12-AC1): added a throwaway `@Configuration @EnableScheduling` class with a `@Scheduled(fixedDelay = 60000)` job and an `ApplicationRunner`, both only logging. Then ran `docker compose up -d --build --wait --wait-timeout 120`:
  - `migrate` log: Flyway "Schema "ncm" is up to date", "Started NcmApplication", then "THROWAWAY startup runner ran" and "THROWAWAY scheduled job ran" (again a minute later). The process never exited.
  - After 2 min 9 s Compose gave up: `Container ncm-backend-1 not started: condition "service_completed_successfully" of service "migrate" not met` / `timeout waiting for dependencies`, exit 1.
  - `docker compose ps -a`: `backend Created`, `migrate Up 2 minutes`, `nginx Up`, `postgres Up (healthy)`.
  - Compose had already removed the old backend container, so the API was down: `/api/v1/system/info` returned 502, while `/` (static files) still returned 200.
  - The live threads in `migrate` included `scheduling-1` and `HikariPool-1` (a non-daemon scheduler and the database pool). Its environment held both `NCM_MIGRATOR_PASSWORD` and `NCM_APP_PASSWORD` (names checked only, not values). So the startup runner ran in a process that has the migrator password.
- Restored: the throwaway class was deleted and the stack rebuilt. `migrate Exited (0)`, `backend healthy`, the API returns 200, and `npm run e2e`: 5 passed.
- Owner question Q4 is in TASKS.md "Needs owner", in plain language, with the follow-up in "Follow-ups". Options: A, a migrate-only profile; B, the official Flyway image; C (found here, recommended), a small separate entry point in our own jar. C runs only Flyway's Java API, with Spring Boot's Flyway version, and starts through Spring Boot's `PropertiesLauncher` (`-Dloader.main=…`). C isn't built or tried yet; check that it starts as expected when it is built.
- R12-AC3: no production code or Compose change is committed. This commit has only TASKS.md and PROGRESS.md.

## 2026-12-18 19:45 — R13
- Result: done
- What changed: every item in spec §R13 is now in TASKS.md "Follow-ups", one line each, naming its trigger. Also added there:
  - from R4: the openapi-ts file check can go if openapi-ts starts failing on a missing input itself;
  - from R7: re-check Lombok's `flagUsage` keys when Lombok is updated;
  - from R12: resolve Q4 before the first `@Scheduled` job or startup runner;
  - from older entries that were only here: the JDK warnings from Lombok and Byte Buddy (T2), and `docker-compose.prod.yml` never having been run (T10).
- R13-AC1: I searched PROGRESS.md for open items. Every one is now in TASKS.md, or already in "Needs owner" (Q2 design tokens, AC13 after push). The T5 note about the app holding the migrator password was closed by the T10 `migrate` service.

## 2026-12-18 19:45 — Summary: spec A1-review-fixes
- Done: R1–R13, 13 commits on `sprint/2026-12-16`, one per task. R7 has its own commit because it added keys (see R7).
- Blocked: none.
- Final state: `./mvnw verify` passes (44 backend tests, plus the frontend checks). The Docker stack starts, and `npm run e2e` passes 5 tests, including the new `AC9_servesHttp2`. No file under `docs/`, and not `README.md`, was changed (`git diff d5dd7eb HEAD -- docs README.md` is empty).
- R12 result: the problem is real. With a scheduled job, `migrate` never exits, the backend never starts, and the API is down (502) after a deployment. Startup work also runs with the migrator password. Owner question Q4 is in TASKS.md, and option C is recommended.
- ⚠️ Owner:
  - Q4 (TASKS.md): choose how database updates run, before the first scheduled job.
  - Decisions to move into the docs (the spec says they go here, not in a spec):
    - R2: the `dev` profile now has `application-dev.yml`, and 500 responses carry an `errorId`.
    - R4: openapi-ts doesn't fail on a missing input, hence the check in its config.
    - R7: experimental Lombok features are now banned by their own keys too.
    - R9: the ESLint ignore list also needed `basePath`.
    - R10: `vitest.setup.ts` is in the app config.
    - R11: I used an upward search, not the spec's Surefire property, so IDE runs work too.
  - `REVIEW.md` and `docs/specs/A1-review-fixes.md` are untracked. I didn't commit them, because docs are yours to handle in this spec.

## 2026-12-18 20:15 — Close out the docs (wrap-up step 2)
- Result: done
- Owner decision: Q4 option C approved. Recorded as `docs/decisions/0002-migrate-step-runs-only-flyway.md` and in TASKS.md. Not built: the TASKS.md follow-up says to build it before the first scheduled job or startup runner.
- What changed:
  - New `docs/decisions/` with 0001 (migrations run as a deployment step, 2026-12-16) and 0002 (option C).
  - `docs/ARCHITECTURE.md` (owner approved step 2), factual updates only, no rule loosened:
    - §4.7: how the Lombok bans are enforced.
    - §5.3: `errorId` on 500s, and 409 for version conflicts.
    - §5.5: the committed API client and its CI check.
    - §6: database roles and the `migrate` step.
    - §8: exception messages are logged only in `dev`; images pinned by digest and actions by commit; npm install scripts off.
    - §9: no Node types in browser code; component CSS declares no custom properties.
    - §10: JUnit 6; where Playwright runs.
    - §11: Stylelint in verify, and the CI steps.
    - §12: the `migrate` container; logging; scheduled jobs never run in `migrate`.
  - `docs/specs/A1-foundation.md`: the body now matches what was built (`migrate`, Flyway never in the running app). Status is "in progress until the first green CI run", and a §7 entry points to the review fixes.
  - `docs/specs/A1-review-fixes.md`: status done; §7 has the decisions that were in PROGRESS.md.
  - `docs/ROADMAP.md`: the A1.1/A1.2 notes. They stay "in progress" until CI is green (AC13), the one acceptance criterion not yet proven.
  - `CLAUDE.md`: the owner's "security comes first" rule (until now only in Claude's local memory), and command notes on committing `src/api` and on `-DskipTests`.
  - `README.md`: the same two command notes.
  - `TASKS.md`: Q4 resolved, follow-up rewritten, and a note to carry "Follow-ups" and open "Needs owner" items into the next sprint's TASKS.md.
  - Committed `REVIEW.md` and `docs/specs/A1-review-fixes.md`, so the review and its spec are on the branch.
- ⚠️ Owner: after the first green CI run, set A1.1 and A1.2 to done in ROADMAP.md and the A1 spec status to done.

## 2026-12-28 — T0 (sprint A1.3_2026-12-28)
- Result: done
- What changed: branch `sprint/A1.3_2026-12-28` from `develop`. New TASKS.md for A1.3, with open "Needs owner" items and "Follow-ups" carried over. A1.3 spec §7: owner decisions, design decisions and acceptance criteria AC1–AC16. ROADMAP: A1.3 in progress; Current Focus spec path fixed (`docs/specs/M.A1/`).
- Owner decisions from sprint planning (also in spec §7.1):
  - One global layered package tree under `com.ncm.app`, replacing package-by-feature. ArchUnit feature rules are replaced by layer rules (approved gate change).
  - The External Service Keys endpoint and page wait for Admin login (A2.7). This sprint builds the backend only.
  - Keys go in a separate database, `ncm_config`, AES-256-GCM encrypted.
  - Email via the SMTP2Go HTTP API (`RestClient`) and Mustache templates.
- Dependency approval: `spring-boot-starter-mustache` (owner, 2026-12-28). No other new dependency is planned.
- ⚠️ Owner: Q5 (email log retention) and Q6 (attachment size limit) are in TASKS.md "Needs owner". Neither blocks the sprint.

## 2026-12-28 — T1
- Result: done. `./mvnw verify` passes (48 backend tests, plus the frontend checks). The regenerated API client is unchanged (`git status frontend/` is clean).
- What changed: `system/*` moved to `com.ncm.app.controller`, `app.service` and `app.dto`; `common/*` to `app.exception`; tests moved with them. `NcmApplication` stays in `com.ncm` so component scanning still covers everything. `ArchitectureTest` rewritten as layer rules (owner-approved gate change). The feature-boundary rules (feature cycles, own-feature services, repositories and entities inside their feature, `common` depends on no feature) are replaced by `AC1_layersDependOnlyOnAllowedLayers` and the placement rules. Kept unchanged: `AC2_controllersDoNotDependOnRepositories`, `AC3_noFieldInjection`, `noAutowiredMethods`, DTO records, `noLombokSuperBuilder`. ARCHITECTURE §3.4, §4.1, §4.2 (Task row), §4.4, §4.6, §5.3, §5.6, §7, §12 and CLAUDE.md Backend rules updated (owner approved in sprint planning). TASKS follow-ups that assumed package-by-feature are reworded.
- Reused: the existing ArchUnit rules and their style.
- Proof (one run with eight throwaway classes, all deleted, none committed): `ArchitectureTest` failed 9 of 14 rules, and each named the throwaway class: layers (a controller holding a `dao` and a `model` field), util/exception depending on `service`, a class in `com.ncm.proof`, a `@RestController` in `service`, a `@Service` in `exception`, an `@Entity` in `dto`, a `@Scheduled` method in `service`, a service returning `List<ProofModel>`, and AC2 (controller → `ProofRepository`).
- Note: the `dao`, `model` and `task` placement rules have `allowEmptyShould(true)` until those layers have classes (T3/T4 remove it where classes appear).

## 2026-12-28 — T2
- Result: done. Backend tests pass (48). Docker stack rebuilt: `migrate` ran Flyway ("Schema "ncm" is up to date") and `Exited (0)`, the backend is healthy, and `/api/v1/system/info` returns 200.
- What changed: new `app.config.DatabaseMigration`, a plain `main` that runs Flyway's Java API for `ncm` and exits, without Spring (decision 0002, option C, now built). The `migrate` service starts it through `PropertiesLauncher -Dloader.main=…`. `IntegrationTest` migrates through `DatabaseMigration.ncmFlyway` (plus the test-only location) before the context starts, and `DatabaseSetupIntegrationTest` reads Flyway info from the same setup. Spring's Flyway stays disabled. The app config no longer holds the migrator user or password, and the test profile no longer turns Spring's Flyway on.
- Security improvement: `migrate` now gets only `NCM_DB_URL` and `NCM_MIGRATOR_PASSWORD`. Before, it also got `NCM_APP_PASSWORD` (variable names checked only). The backend has no migrator password.
- Reused: Spring Boot's managed Flyway version (no new dependency; `spring-boot-starter-flyway` stays for `flyway-core`).
- Note: without Spring, Flyway logs through Logback's default console setup (INFO, plain text), also in `prod`. Flyway logs no credentials.

## 2026-12-28 — T3
- Result: done. `./mvnw verify` passes (57 backend tests). Docker stack: `migrate` applied `config` V1 and exited 0, the backend is healthy, `/api/v1/system/info` returns 200, and `npm run e2e` passes 5 tests.
- What changed:
  - `docker/postgres/init/02-create-ncm-config-database.sql`: database `ncm_config`, schema `config`, roles `ncm_config_migrator` (owner) and `ncm_config_app`. Only those two roles may connect, and nobody may create objects in `public`.
  - `db/config-migration/V1__restrict_flyway_history.sql`.
  - `DatabaseMigration` migrates both databases. It reads all four settings before migrating anything.
  - `ConfigDatabase` (in `app.config`): its own two-connection Hikari pool plus a `JdbcClient`. It's deliberately not a `DataSource` bean, so the main database keeps Spring Boot's auto-configuration.
  - Env vars `NCM_CONFIG_DB_URL`, `NCM_CONFIG_APP_PASSWORD` (backend) and `NCM_CONFIG_MIGRATOR_PASSWORD` (postgres and migrate only), in `.env.example` and Compose with `${VAR:?}`.
  - README: how to add `ncm_config` to an existing volume.
- Tests: `ConfigDatabaseIntegrationTest` covers AC2 (config migrations run as `ncm_config_migrator`) and AC3: `ncm_app` is refused; `ncm_config_app` reads and writes rows, but can't create or drop tables or read the Flyway history; no migrator password in the app's environment. `DatabaseSetupIntegrationTest.AC15` now expects the two new roles as well. The requirements changed; the check is unchanged.
- Upgrade path checked on the existing dev volume: I ran the init script against it with `psql` (it's safe to re-run), and didn't delete the volume. Before that, `migrate` failed with "Unable to obtain connection … ncm_config", and the backend correctly never started.
- Docker env (names only): backend has `NCM_APP_PASSWORD`, `NCM_CONFIG_APP_PASSWORD` and both URLs; migrate has the two migrator passwords and both URLs. `has_database_privilege('ncm_app','ncm_config','CONNECT')` = false.
- Reused: the `01-` init script's structure, the `V2__restrict_flyway_history` rule, and the `IntegrationTest` container. The local `.env` got the three new variables (random values).
- ⚠️ Owner: a server that already has a database volume needs the README step above (add the env vars, run the `02-` script once) before deploying this sprint.

## 2026-12-28 — T4
- Result: done. `./mvnw verify` passes (75 backend tests). Docker: `migrate` applied `config` V2 and exited 0, the backend is healthy, and `npm run e2e` passes 5 tests.
- What changed:
  - `config` V2: tables `external_service_key` (nonce, ciphertext, updated_at) and `external_service_key_change` (audit: name and time only). `ncm_config_app` has no UPDATE or DELETE on the audit table, so it is append-only at the database level.
  - `KeyEncryption` (JDK AES-256-GCM, a random 12-byte nonce per write, the key name as associated data). The key comes from `NCM_CONFIG_ENCRYPTION_KEY`; a missing or invalid key stops startup, and the error never quotes the key.
  - `ExternalServiceKeyService`: `updateKey`, `requireKeyValue`, `listKeyStatuses`.
  - `ExternalServiceKeyRepository` (in `dao`, on `ConfigDatabase`): one SQL statement stores the key and its audit row together, so the second database needs no transaction manager.
  - DTOs `ExternalServiceKeyName` (enum), `SecretValue` (masked `toString`) and `ExternalServiceKeyStatusResponse`; model `StoredExternalServiceKey`.
  - `ArchitectureTest`: `allowEmptyShould` removed from the repository rule, now that `dao` has a class. It stays on the entity and task rules.
- Env: `NCM_CONFIG_ENCRYPTION_KEY` in Compose (backend only), `.env.example`, README and CI. The placeholder in `.env.example` is invalid on purpose, so a server can't start on the example key; CI generates a real key with `openssl rand -base64 32` when it creates its `.env`. My local `.env` got a generated key.
- Tests:
  - `KeyEncryptionTest`: AC4 round trip, no plain text, a fresh nonce each time; rejects tampered ciphertext, a value moved to another key name, and a different encryption key. AC5: invalid or short keys are refused.
  - `ExternalServiceKeyServiceTest`: missing-key code, blank value refused, AC7 statuses without values, masked `SecretValue`.
  - `ExternalServiceKeyServiceIntegrationTest`: AC4 stored ciphertext and log line hold no value; AC6 the next read returns the updated value; AC7 one audit row per change, no value column, and audit rows can't be updated or deleted.
- AC5 proof on the real image: `docker compose run backend` with the placeholder key exited 1 with "NCM_CONFIG_ENCRYPTION_KEY must be 32 random bytes, base64-encoded", and the log never contained the placeholder.
- Reused: `ConfigDatabase` (T3), `BusinessRuleException`, the `IntegrationTest` base.
- ⚠️ Owner: the encryption key needs a master copy in your password manager. If it is lost, the stored keys can't be decrypted and must be entered again. Rotating it isn't built; record it as a future task if you want it.

## 2026-12-28 — T5
- Result: done. `./mvnw verify` passes (91 backend tests).
- What changed:
  - `spring-boot-starter-mustache` (jmustache 1.16, owner approved). Its MVC view resolver is off (`spring.mustache.enabled: false`).
  - `ncm` V3: `email_template` and `email_layout` (one row, `CHECK (id = 1)`), with the accessible layout seeded: `lang`, `role="presentation"` tables, 600px column, inline styles, system fonts, high-contrast colours, and a plain-text layout.
  - Entities `EmailTemplate` and `EmailLayout` (`app.model.email`), Spring Data repositories (`app.dao.email`), DTOs (`app.dto.email`), MapStruct `EmailTemplateMapper`.
  - `EmailTemplateRenderer`: HTML values are escaped, text and subject are not, and the subject is forced onto one line.
  - `EmailTemplateService`: `listTemplates`, `getTemplate`, `updateTemplate`, `getLayout`, `updateLayout`, `renderTemplate`, `previewTemplateDraft`.
  - `ArchitectureTest`: `allowEmptyShould` removed from the entity rule. Only the task rule keeps it.
- Decisions (go into spec §7 in T9):
  - Values are looked up through a map-only collector (jmustache `BasicCollector`), not jmustache's default reflection. Otherwise an Admin-edited template could call Java methods on the values, e.g. `{{callsign.class.name}}`. A test proves it can't.
  - The layout wraps the rendered body through `{{{body}}}` instead of a Mustache partial. It's simpler, and the compiler has no template loader, so templates can't include anything.
  - A missing value or broken syntax is a `BusinessRuleException` (`EMAIL_TEMPLATE_VALUE_MISSING`, `EMAIL_TEMPLATE_INVALID`). Edits are checked before they are saved.
  - Optimistic locking compares the version the Admin edited with the current one and returns 409 (`ConflictException`). `@Version` also covers concurrent transactions.
  - `DatabaseMigration` turns off Flyway placeholder replacement: the seeded layout's `${{{body}}}` was read as a Flyway placeholder. We use no Flyway placeholders.
- Tests: `EmailTemplateRendererTest` (AC8 escaping, map-only lookup, nested lists; AC9 layout wrap; one-line subject; missing value; invalid syntax). `EmailTemplateServiceIntegrationTest` (AC9 seeded layout; AC8 draft preview, saved edit, stale version → conflict, unparseable edit refused, layout locking; list order; unknown template → not found). A test-only repeatable migration adds `test-greeting`.
- Reused: `NotFoundException`, `ConflictException`, `BusinessRuleException`, the MapStruct setup from A1.
- No REST endpoints yet, so the API client is unchanged.

## 2026-12-28 — T6
- Result: done. `./mvnw verify` passes (98 backend tests).
- What changed:
  - `ncm` V4: `email_log` (recipients as `text[]`, status `CHECK`, bodies, template key, provider email ID, failure reason, bulk batch ID) and `email_log_attachment` (name, type, size only).
  - Entity `EmailLog`: `markPending`, `markSent` and `markFailed`; it finishes only once. Also `EmailLogAttachment` (embeddable), `EmailLogStatus`, and `EmailLogFilter` (a record in `model`, because `dao` may not use `dto`).
  - `EmailLogRepository`: one native query with optional filters (SpEL `:#{#filter.x}`, typed casts so null filters work), newest first, paginated.
  - `EmailLogService`: `recordPending`, `markSent`, `markFailed` (each its own short transaction), `searchEmailLogs`, `getEmailLog`.
  - MapStruct `EmailLogMapper`. DTOs `PendingEmail`, `EmailAttachmentSummary`, `EmailLogSearchCriteria`, `EmailLogSummaryResponse` and `EmailLogResponse`; status is text in DTOs, because `dto` may not use `model` enums.
- Syslog: "Email {id} recorded as PENDING", "Email {id} SENT, provider email ID {id}", "Email {id} FAILED". No address, subject or failure reason reaches the syslog; a test proves it.
- ⚠️ Owner: `ArchitectureTest.AC1_servicesNeverReturnModelClasses` is narrowed to methods of **public** classes. A package-private MapStruct mapper must return entities (dto → entity, ARCHITECTURE §4.2), and nothing outside its package can call it. Re-proved: a throwaway public `@Service` returning `Optional<EmailLog>` still fails the rule (removed, not committed). Please confirm this narrowing.
- Tests (`EmailLogServiceIntegrationTest`): AC10 every detail stored; syslog IDs only; finished once. AC11 recipient search ignores case across To, Cc and Bcc; status, template, batch and time filters; newest-first paging; unknown status refused.
- Reused: `NotFoundException`, `BusinessRuleException`, the MapStruct setup, the `IntegrationTest` base.

## 2026-12-28 — Handoff after T6
- Result: session paused at the owner's request (context nearly full). T0–T6 done, T7–T9 open.
- The next session starts at T7. The step-by-step workplan, confirmed facts, and open ⚠️ owner items are in TASKS.md under "Handoff workplan".
- Working tree clean; the Docker dev stack is running and healthy with both databases migrated (`config` V2, `ncm` V2; V3/V4 apply on the next `migrate` run).

## 2026-12-28 — Owner decisions after handoff
- T7 failed send: the owner chose a new `ExternalServiceException` mapped to HTTP 502, code `EMAIL_NOT_SENT`, with a fixed detail. ARCHITECTURE §5.6 (and the §5.2 table) may be updated for it. The handoff workplan (TASKS.md, T7 step 6) is updated. I had recommended `BusinessRuleException` only to avoid a doc change, which was the wrong reason: the failure is the provider's, not a broken business rule.
- New standing rule in CLAUDE.md ("Design decisions"): pick the best design, never the option that avoids a doc change. If the best design conflicts with a document, take the conflict and the reasons to the owner.

## 2026-12-28 — T7
- Result: done. `./mvnw verify` passes (118 backend tests).
- What changed:
  - `EmailService`: `sendEmailBasic(EmailDetails, EmailBody)` and `sendEmailTemplate(EmailDetails, templateKey, values)`. Both return the email log ID.
  - `Smtp2GoClient` on `RestClient` (`Smtp2GoConfiguration`: base URL `ncm.smtp2go.base-url`, 10 s connect and 120 s read timeout, never follows redirects, so the API key can't go to another host).
  - `ExternalServiceException(code, message)` → HTTP 502, in `GlobalExceptionHandler`, ARCHITECTURE §5.2 and §5.6 (owner approved). Code `EMAIL_NOT_SENT` with a fixed message.
  - `OutgoingEmailRules`, checked before anything is logged or sent: a To address, a body, no line breaks in header values (they could add a hidden recipient), and the attachment limit.
  - `RenderedEmail` is renamed to `EmailBody`: a rendered template and a basic email have the same three fields, so they share one record.
- SMTP2Go's API, checked against its docs (https://developers.smtp2go.com/reference/send-standard-email): the expected request and response format was right. HTTP 200 can still contain refused recipients, so the client checks `failed`. `fastaccept` stays off, because with it on SMTP2Go doesn't report refused recipients.
- Q6 answered (owner: as high as SMTP2Go allows). SMTP2Go's limit is 50 MB for the whole email, including content, attachments and headers (https://developers.smtp2go.com/docs/adding-attachments). Encoding makes files about 37% larger, so the limit is **36 MB of files** (about 49.3 MB as sent), which leaves about 0.7 MB for the body and headers. Many recipients' mail servers accept less than this (often 20–25 MB); such an email bounces after SMTP2Go accepted it.
- Decisions (go into spec §7 in T9):
  - The send methods refuse to run inside a transaction (`Propagation.NEVER`). The workplan said "no `@Transactional`", but then a caller's transaction would stay open during the HTTP call, and its rollback would erase the `FAILED` log row. Callers such as A2.2 must send after their own transaction commits.
  - `EmailService` reads the API key on every send, before the log row is written, and passes it to the client. A missing key therefore leaves no `PENDING` row behind.
  - SMTP2Go's error text travels in `EmailRefusedException.reason` and goes only to the email log.
  - If there is no usable response (e.g. a timeout), the email is logged `FAILED` with "may have been sent". There is no automatic retry, because it could send twice.
  - One email to several recipients counts as failed if SMTP2Go refuses any of them. The reason gives both counts.
- ArchUnit narrowing (T6): confirmed by the owner, on condition that it doesn't adversely impact the app. It doesn't: `ArchitectureTest` runs only in the build, and public services are still checked.
- Tests: `Smtp2GoClientTest` (AC12, AC14), `EmailServiceIntegrationTest` (AC6, AC12, AC13, AC14, AC16), `GlobalExceptionHandlerTest` (502).
- Not tested: a real send through SMTP2Go. That needs a real API key and a verified sender.
- Reused: `ExternalServiceKeyService`, `EmailTemplateService`, `EmailLogService`, `EmailLogMapper`, the `IntegrationTest` base.

## 2026-12-28 — T8
- Result: done. `./mvnw verify` passes (121 backend tests).
- What changed: `EmailService.sendBulkEmailTemplate(BulkEmailRequest)` returns `BulkEmailResult(batchId, sentCount, failedEmailLogIds)`. New DTOs `BulkEmailRequest`, `BulkEmailRecipient` and `BulkEmailResult`. Single and bulk sends share one private `deliver` method, which logs, sends and records the result; a single send then throws on failure, and a bulk send counts it.
- Decisions (go into spec §7 in T9):
  - Every email in the batch is rendered and checked before the first one is sent. A missing template value for one recipient therefore refuses the whole batch, instead of stopping it halfway.
  - Only a failed send is skipped over. Other errors, such as a lost database connection, stop the batch.
  - Emails are sent one after another, in the caller's thread. A large batch takes a while, so a web request shouldn't wait for one.
- Tests (`EmailServiceIntegrationTest`, AC15): one email per recipient with a shared batch ID and only their own values; continues after a failure and reports it; a mistake for one recipient is refused before anything is sent.
- Reused: T7's send path, `OutgoingEmailRules`, `EmailTemplateService`.

## 2026-12-28 — T9
- Result: done. Docs updated: ARCHITECTURE §1, §6, §8.1 and §12; spec §7.2 and status; ROADMAP A1.3 done; TASKS follow-ups. `.env.example` and README already cover this sprint: T7 and T8 added no environment variables.
- Final checks: `./mvnw verify` passes (121 backend tests, 6 frontend tests), with the API client unchanged. `docker compose up -d --build --wait`: `migrate` applied `ncm` V3 and V4 and exited 0, the backend is healthy, `/api/v1/system/info` answers, and `npm run e2e` passes 5 tests.
- Acceptance criteria: AC1–AC16 each have at least one named test. That `migrate` runs only Flyway and then exits (AC2) is proven by the Docker runs in T2, T3 and today.
- Not checked: the stack from an empty database volume. That needs `docker compose down -v`, which deletes the dev database, so it waits for the owner's OK. The integration tests do run the same init scripts and migrations on an empty database.

## 2026-12-28 — Summary: sprint A1.3
- Done: T0–T9. Blocked: none. Nothing pushed.
- ⚠️ Owner:
  - No real email has been sent yet. The code was tested against a mock of SMTP2Go's documented API, and there is no way to enter the SMTP2Go keys until A2.7 (or A2.2). A2.1's email 2FA codes need them earlier, so consider moving the keys endpoint forward.
  - Q5 is open: how long to keep email logs. They hold full email bodies, so 2FA codes and reset links would be readable there by Admins. Decide before A2.1 sends its first code.
  - A server with an existing database volume needs the README step that adds `ncm_config` before this sprint is deployed (T3).
  - Keep a master copy of `NCM_CONFIG_ENCRYPTION_KEY`; rotating it isn't built (T4).
  - ROADMAP "Current Focus" still names A1.3. Set the next feature at sprint planning.

## 2026-12-28 — Owner follow-ups after A1.3
- Result: done. `./mvnw verify` passes (125 backend tests, 6 frontend tests).
- Layer proof with a real entity and repository (open follow-up from A1, now closed): a throwaway controller holding `EmailLog` and `EmailLogRepository`, and a throwaway `@Scheduled` method in `service`, made `ArchitectureTest` fail on each. Both removed, not committed.
- Owner decisions: email logs are kept forever, with a developer setting to change that; the External Service Keys page is built in A2.1; `docker compose down -v` approved for this one test.
- Email transaction rule: documented in decision 0003 (with the pattern to follow), ARCHITECTURE §4.8 and CLAUDE.md. Checked: `afterCommit` callbacks are refused too.
- Email log retention (AC17): `ncm.email-log.retention-days`, 0 = forever. `EmailLogTask` runs nightly at 03:00 and calls `EmailLogService.deleteExpiredEmailLogs`. This is the first scheduled job, so `allowEmptyShould` is gone from the task rule in `ArchitectureTest`.
- Deployment: a new one-off Compose service, `database-setup`, runs the init scripts before `migrate` on every start. It replaces the manual README step for older volumes. It holds the Postgres superuser password, runs only on the internal network, and exits.
- Rehearsals:
  - Upgrade, in a separate Compose project with the production settings and a self-signed certificate: a volume without `ncm_config` was upgraded by the normal deploy command. The backend was healthy, HTTPS and HSTS answered, and logs were JSON.
  - A wrong superuser password makes `database-setup` exit 2; `migrate` and `backend` wait for it to succeed.
  - Dev stack from an empty volume (`docker compose down -v`; the database held no user data): healthy, and `npm run e2e` passed 5 tests.
- Not done: Let's Encrypt (certificate, renewal, key readable by nginx). It needs the domain name (P8).
- ⚠️ Owner: Q5 (mask codes and links in the email log) and Q7 (Admin login for the keys page) in TASKS.md.
- Next: plan A2.1, with a new TASKS.md that carries over "Needs owner" and "Follow-ups". Set ROADMAP "Current Focus" to it.

## 2026-12-28 — Hidden codes in the email log, and A2 preparation
- Result: done. `./mvnw verify` passes (128 backend tests, 6 frontend tests).
- Owner decisions: A2.1 and A2.2 are one development cycle (build order in the A2.1 spec); lifetimes for codes and links (A2.2 spec §3.2); codes and links are hidden in the email log.
- What changed (AC18): a template value passed as a `SecretValue` is sent to the recipient but stored as `[hidden]` in the email log, in the subject and both bodies, at any depth, for single and bulk sends. The template is rendered twice, so the log can't pick up the real value from the sent text. Rules added to ARCHITECTURE §8 and CLAUDE.md.
- Limit: this works only if the feature passes the code or link as a `SecretValue`. The A2.2 spec asks for a test per email.
- Not built: the lifetimes. They belong to the A2 login code.
- Reused: `SecretValue` (T4), the template renderer (T5).
- ROADMAP "Current Focus" is now A2.1 and A2.2.
- ⚠️ Owner: Q8–Q13 in TASKS.md must be answered before A2 can be planned. A2.1 and A2.2 also have no acceptance criteria yet.

## 2026-12-28 — Owner decisions for A2.1 and A2.2 (Q2, Q8–Q13)
- Result: done (docs only).
- Q8: the station cookie never expires. Q9: Admins are separate accounts from Users. Q10: unauthenticated licensees are identified by a token in their cookie, with no temporary User. Q11: the first Admin gets an initial password from an environment variable, and must change it and set up TOTP at first login. Q12: dependencies approved; the exact TOTP and QR libraries are named in the sprint plan. Q2 and Q13: the developing agent designs the pages and token values, and the owner adjusts them.
- Q9 and Q8 overrule my recommendations. Don't reopen them.
- Updated: ARCHITECTURE §8, DOMAIN, PRODUCT, specs A2.1 and A2.2, CLAUDE.md (design rule), TASKS.md.
- Added while updating: browsers cap cookies at about 400 days, so "forever" needs a renewal on every visit; and only a hash of the token is stored.
- Next: the owner's review of sprint A1.3 (`REVIEW.md`), then its fixes, then planning A2.1 + A2.2.

## 2026-12-28 — R0 (spec A1.3-review-fixes)
- Result: done (docs only).
- What changed: R1–R7 added to TASKS.md and the finished handoff workplan removed. `REVIEW.md` and the spec are committed.
- Checked the spec against earlier owner decisions before starting, as the owner asked: no conflicts.

## 2026-12-28 — R1 (spec A1.3-review-fixes)
- Result: done. `./mvnw verify` passes (130 backend tests). The new tests failed before the change.
- What changed: if an email carries a hidden code or link (`OutgoingEmail.hasHiddenValues()`), its failure reason holds only the HTTP status or the recipient counts. Other emails keep SMTP2Go's text.

## 2026-12-28 — R2 (spec A1.3-review-fixes)
- Result: done. `./mvnw verify` passes (133 backend tests). The new tests failed before the change.
- What changed: `updateLayout` renders both layouts with a sample body before saving. New code `EMAIL_LAYOUT_BODY_MISSING`. The separate syntax check there was redundant and is gone.
- Seen in the failing run: the bad layout that was saved broke two unrelated email tests, so the finding was real.
- Reused: `EmailTemplateRenderer.render`.

## 2026-12-28 — R3 (spec A1.3-review-fixes)
- Result: done. `./mvnw verify` passes (145 backend tests). The new tests failed before the change.
- What changed: `OutgoingEmailRules` refuses a To, Cc or Bcc entry that is not one plain address. New code `EMAIL_ADDRESS_INVALID`; the message never quotes the address.
- Choice: "quote" in the spec means the double quote. An apostrophe is allowed, because addresses such as `o'brien@example.org` are valid.

## 2026-12-28 — R4 (spec A1.3-review-fixes)
- Result: done. `./mvnw verify` passes (147 backend tests). The new tests failed before the change.
- What changed: `EmailBody.toString()` is masked, which also covers `RenderedTemplate` and `OutgoingEmail`. The permitted edit to the AC18 renderer test is made.
- ⚠️ Owner: one addition to the spec. Spring's `RestClient` writes the request body to its debug log, so the private `SendPayload` record in `Smtp2GoClient` is masked too. Without this, turning on debug logging would print codes and addresses. A test proves it.

## 2026-12-28 — R5 (spec A1.3-review-fixes)
- Result: done. `./mvnw verify` passes (148 backend tests). The new tests failed before the change.
- What changed: `updateKey` refuses a value with a control character. New code `EXTERNAL_SERVICE_KEY_INVALID`; the message never quotes the value. The catch in `Smtp2GoClient` stays, as the spec says.

## 2026-12-28 — R6 (spec A1.3-review-fixes)
- Result: done (docs and one Javadoc).
- What changed: spec A1.3 §7.2 (key audit, Admin check in A2.1, errors after sending, and the decisions from R1–R5), the Javadoc of `ExternalServiceKeyService`, two broken paths to `A1-review-fixes.md`, and three follow-ups in TASKS.md.
- Found while testing R2: a layout or template that includes another one (`{{>name}}`) gives a 500 instead of a clear error. A layout like that isn't saved. Added to the A2.7 follow-up.

## 2026-12-28 — R7 and summary (spec A1.3-review-fixes)
- Result: done. `./mvnw verify` passes (148 backend tests, 6 frontend tests) and `frontend/src/api/` is unchanged. The Docker stack was rebuilt and is healthy; `npm run e2e` passes 5 tests.
- Findings:
  - 1 (provider text could quote a secret): fixed, 4a0f6bb.
  - 2 (a layout can break every email): fixed, 6584997. The same gap for a single template is a follow-up for A2.7.
  - 3 (key audit has no "who"): documented, 898319b. Built in A2.1, when Admins exist.
  - 4 (several addresses in one entry): fixed, 8d9fa91.
  - 5 (database error after sending): documented, 898319b. Reporting for a stopped batch is a follow-up.
  - 6 (rendered emails print their content): fixed, c3184bf.
  - 7 (bad API key found too late): fixed, 5526952. The catch in `Smtp2GoClient` stays, as the spec says.
  - 8 (docs out of step): fixed, f669abe and 898319b.
- ⚠️ Owner:
  - Approve the ARCHITECTURE §6 change: key audit rows also hold the Admin (TASKS.md "Needs owner").
  - R4 has one addition that the spec didn't name: the request record in `Smtp2GoClient` is masked, because Spring's debug log would print it.

## 2026-12-28 — Owner approval: Admin in the key audit
- Result: done (docs only). ARCHITECTURE §6 now says key audit rows also hold the Admin who made the change. It is built in A2.1 (build step 3), and the follow-up in TASKS.md is updated.
- Next: the owner pushes and merges the branch. Then plan A2.1 + A2.2.

## 2026-12-28 — CI fix: port 443 in use on the runner
- Result: fixed locally; needs a push to confirm in CI.
- Problem: the first CI run failed at "Start the stack": `failed to bind host port 0.0.0.0:443 … address already in use`. The steps before it, including `./mvnw verify`, had passed.
- Likely cause: some GitHub runners have GitHub's `outbound-proxy` on `127.0.0.2:443` (actions/runner-images issue 15496, reported for arm64; other projects report it elsewhere). Linux then refuses `0.0.0.0:443`. Reproduced in a container: with a listener on `127.0.0.2:443`, `0.0.0.0:443` fails and `127.0.0.1:443` works. Not confirmed for our run, because its log doesn't show what held the port.
- What changed: `.github/docker-compose.ci.yml` publishes nginx on `127.0.0.1` only, and only CI uses it. A failed run now also lists the listening ports.
- Checked: the stack started with the CI file, and `npm run e2e` passed 5 tests. Development and production are unchanged.

## 2026-12-28 — T0 (sprint A2.1 + A2.2)
- Result: done (docs only).
- Owner approvals (2026-12-28): the whole sprint plan, every item under "Smaller choices", every document change listed in the plan, and all acceptance criteria. The owner also asked for T0 to T20 to be built in one go, stopping only for a question that needs them.
- What changed: branch created from `develop`; acceptance criteria and owner decisions added to both specs; the sign-up flow (A2.2 §3.2) and the sprint's scope for callsign tokens (§3.4) changed; ARCHITECTURE §1, §6, §8 and §8.1; ROADMAP; a new TASKS.md.
- ARCHITECTURE §6 now says every key audit row holds the Admin. That becomes true in T9.
- Follow-ups that this sprint builds are gone from TASKS.md: the keys endpoint and page, the Admin in the key audit, a real email, 2FA codes after commit, forwarded headers, security errors, and Bean Validation. The others are carried over unchanged.

## 2026-12-28 — T1 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (161 backend tests, 8 frontend tests), with the API client unchanged.
- What changed:
  - Starters for security and validation, with their test starters. The session starter comes in T2, because its cleanup job needs the tables.
  - `config.security.SecurityConfiguration`: CSRF token in a cookie that the frontend sends back in a header, `/api/v1/admin/**` for Admins only, `POST /api/v1/logout`. Refused requests aren't remembered, so a guest never gets a session.
  - `SecurityProblems` passes errors from Spring Security's filters to `GlobalExceptionHandler`: 401 `UNAUTHORIZED`, 403 `FORBIDDEN`, 403 `CSRF_TOKEN_INVALID`. A broken login check gives 500, not 401. An invalid body gives 400 with `fieldErrors` (field and message, never the value).
  - Proxy headers: `server.forward-headers-strategy: native`, and nginx now overwrites `X-Forwarded-For`.
  - Frontend: `src/lib/csrf.ts` adds the token to every request.
- Decision: Spring's site-wide security headers are off, because nginx sends them for every response. Spring's HSTS would also have forced HTTPS on `localhost` in development.
- Proved (AC7): a throwaway unprotected endpoint made `EndpointProtectionTest` fail with "getOpen is open". Removed, not committed.
- `SystemInfoControllerTest` now runs without the security filters: a slice test doesn't load our security setup, and Spring Boot's default one refuses everything. `SystemInfoIntegrationTest` covers the endpoint with the real setup.
- Not checked yet: the forwarded address and HTTPS scheme behind the real nginx. That needs the Docker stack; T3 (forged header) and T8 (first browser test) cover it.
- Reused: `GlobalExceptionHandler`, the `IntegrationTest` base, the generated client's interceptors.

## 2026-12-28 — T2 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (173 backend tests, 8 frontend tests). No pages, so `npm run e2e` was not run.
- What changed:
  - Spring Session JDBC with its tables in V5. Cookie `__Host-NCM-SESSION`: `HttpOnly`, `Secure`, `SameSite=Lax`, 30 days.
  - `AccountSessions`: sign in without a password (for sign-up), renew the cookie, end all sessions of an account.
  - Every login starts a new session with a new ID and CSRF token, and with the account's idle limit. `SessionAgeLimitFilter` ends an Admin's session after 8 hours.
  - `GET /api/v1/session` (public) tells whether the visitor is a guest, User or Admin, and renews the cookie. T4 and T19 extend it.
- The cookie is set in code, not in `application.yml`: Spring Boot ignores those settings in MockMvc tests, so the tests would have checked other values.
- Tests: `TestLogin` logs a test browser in to any account; `CsrfToken.csrfToken()` replaces Spring's `csrf()`, which changes the shared application context and broke the AC3 tests.
- Not checked yet: the login itself (T6 and T13 add the endpoints) and the cookie in a real browser (T8).
- Reused: the CSRF token repository, the `IntegrationTest` base.

## 2026-12-28 — T3 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (196 backend tests, 8 frontend tests), with the API client unchanged. No pages, so `npm run e2e` was not run.
- What changed:
  - `NewPasswordService` is the one way to get the hash of a new password, so no password skips the rules. It refuses to run in a transaction, because it asks Have I Been Pwned.
  - `LoginPauseService` counts password attempts in the new table `login_attempt` (V6); `LoginAttemptTask` deletes expired rows every night.
  - nginx limits requests to the login paths. The proxy headers are now set once for the whole server.
  - Spring's own log line about a failed leak check is off, because it quotes the start of the password's hash. The app logs a safe one instead.
- Checked with the nginx image and this template in throwaway containers, in front of a small test server: a forged `X-Forwarded-For` and `X-Forwarded-Proto` are replaced by the real address and `https`. 30 fast login requests gave 23 answers and 7 times 429; other paths were not limited.
- Not checked yet: that the backend itself uses that address for the pause. That needs the login endpoint: T6, and a browser test in T8.
- Tests replace Have I Been Pwned with `LeakedPasswordStub`. The real check is tested against a local server.
- ⚠️ Owner: new follow-up in TASKS.md. On the production server, check that nginx sees each visitor's real address.
- Reused: `BusinessRuleException`, `SecretValue`, `AccountKind`, the `IntegrationTest` base, the client setup from `Smtp2GoConfiguration` as a pattern.

## 2026-12-28 — T4 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (252 backend tests, 8 frontend tests), with the API client unchanged. The Docker stack was rebuilt and is healthy, and `npm run e2e` passes 5 tests.
- What changed:
  - `TotpService` turns on an authenticator app and checks its codes; `RecoveryCodeService` makes and checks recovery codes. Tables in V7.
  - `SecondFactorFilter` and `SecondFactorProvider` are the second login step. `LoginPauseService` also counts wrong codes.
  - `AccessRules` holds the four rules that services use from now on. The URL rule for `/api/v1/admin/**` now needs the code too.
  - New required setting `NCM_TOTP_ENCRYPTION_KEY`, in `.env.example`, Compose, CI, README and the test base class.
  - `KeyEncryption` is now `config.SecretEncryption`, with one key per kind of secret. Its tests moved with it; only names and the variable in the error message changed.
  - `LoginAttemptRepository` moved to `dao.login`, next to the new repositories.
- Checked on the real image: with the placeholder key the backend exits with 1 and names the variable, never the value.
- Not there yet: no endpoint turns TOTP on (T7, T16), and the password logins come in T6 and T13. The second step isn't in the API document yet; T6 adds it together with the login endpoints. `GET /api/v1/session` doesn't show an owed second step yet (T5).
- ⚠️ Owner:
  - A generated `NCM_TOTP_ENCRYPTION_KEY` was added to the local `.env`. Keep a copy in the password manager, and set another one on the server.
- Reused: `LoginAttemptRepository`, `Sha256`, `SecurityProblems`, the encryption of External Service Keys, `TestLogin`.

## 2026-12-28 — T5 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (256 backend tests, 30 frontend tests). The Docker stack was rebuilt, and `npm run e2e` passes 5 tests.
- What changed:
  - `GET /api/v1/session` also tells which login step is owed. `AccessRules.owesSecondFactor()` decides it with the rules that services use.
  - `tokens.css` has the real Day and Night values. Shared components in `src/components/`: `Page`, `Panel`, `Button`, `ButtonRow`, `ErrorMessage`, `Form`, `TextField`, `Dialog`.
  - Forms: `useSchemaForm` (React Hook Form + Zod) with `Form`, which also shows the API's errors at the right field.
  - `useSession`, `ProtectedRoute` and `createQueryClient`. No page is protected yet: T8 adds the first.
  - New packages, all approved: react-hook-form 7.94.0, zod 4.6.7, `@hookform/resolvers` 7.0.37, `@radix-ui/react-dialog` 1.3.8.
- The Content-Security-Policy stays as strict as it was. Zod's generated code is turned off, and the dialog has its own backdrop, because both would have been blocked.
- Checked in Chromium with a temporary page (not committed) under the same Content-Security-Policy: Day and Night mode, 1280 and 360 pixels wide, keyboard only. No browser errors and no sideways scrolling.
- Checked in Chromium: the browser keeps and returns the session cookie and the CSRF cookie through the Vite dev server. The session cookie came from a stand-in server, because there is no login yet (T8). Safari and Firefox were not checked.
- Proved: a too light grey in `tokens.css` makes the contrast test fail.
- ⚠️ Owner: please look at the design. Every colour, size and space is in `tokens.css`.
- Reused: `AccessRules`, `theme.ts`, `renderWithQueryClient`, the stylelint rules for tokens.

## 2026-12-28 — T6 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (270 backend tests, 30 frontend tests). The Docker stack was rebuilt, and `npm run e2e` passes 5 tests (no new pages).
- What changed:
  - Table `admin_account` (V8) and `POST /api/v1/admin/login`. Spring Security checks the password; `AdminLoginProvider` adds the login pause.
  - New error code `PASSWORD_WRONG` (401), the same for a wrong password and an unknown address.
  - The Admin login, second step and logout are in the API document, and the frontend client has `logInAdmin`, `enterSecondFactor` and `logOut`.
- Proved on the real Docker stack (A2.1 AC14), with an unknown address and two throwaway containers that called nginx from different addresses:
  - After 5 wrong passwords, the sixth attempt was paused, also with forged `X-Forwarded-For`, `X-Real-IP` and `Forwarded` headers.
  - With a different forged address on every attempt, the sixth was still paused.
  - The other container could still try the same email. So the app uses the caller's address, not nginx's.
  - The right password during a pause was tested only in the integration tests, because the development database has no Admin yet.
- Only partly covered until User accounts exist: A2.2 AC3 (same email in both, one password never opens the other) and AC4 (`/login` reveals nothing; a User login ends an Admin's session). T13 must add those tests.
- No code creates an Admin yet: T7 adds the first one. Tests use `TestAdmins`.
- Reused: `LoginPauseService`, `loginSessionStrategy`, `SecurityProblems`, the pattern of `SecondFactorFilter`, `TestLogin`.

## 2026-12-28 — T7 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (299 backend tests, 31 frontend tests). The Docker stack was rebuilt, and `npm run e2e` passes 5 tests (no new pages).
- What changed:
  - `FirstAdminTask` creates the first Admin at startup from `NCM_FIRST_ADMIN_EMAIL` and `NCM_FIRST_ADMIN_PASSWORD`, only if there is none. Both are in `.env.example`, Compose, CI, README and the test base class. Compose doesn't require them.
  - `AdminSetupService` and its two endpoints under `/api/v1/admin-setup`: new password, name and TOTP, saved together. No new migration was needed.
  - `GET /api/v1/session` gives the new step `ADMIN_SETUP`.
  - `SecretValue` can be used in request bodies.
- Changed tests: two tests expected `SECOND_FACTOR` for an Admin without TOTP. That Admin now owes `ADMIN_SETUP`. One test now sets up TOTP first, and the other expects the new step.
- Checked on the real Docker stack:
  - With no Admin, a missing password and the placeholder each stop the backend with exit code 1 and a message that names the variable. The log doesn't show the email address.
  - With real values the first Admin was created and could log in, owed the setup, and got 403 on an Admin path.
  - Once the Admin existed, the backend started with both variables empty.
- Not checked on the real stack: completing the setup, because that would use up the owner's first Admin. The integration tests cover it, and T8 adds a browser test.
- ⚠️ Owner: generated values for both variables were added to the local `.env`, with the address `first-admin@example.com`. After T8, log in with them, complete the setup and remove both lines. No email can reach that address, so set a real one when Admins can be changed (T18).
- Reused: `NewPasswordService`, `TotpService`, `AccountSessions`, `AccessRules`, `EmailAddresses`, `TestAdmins`, `TestLogin`.

## 2026-12-28 — T8 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (backend tests unchanged, 48 frontend tests). `npm run e2e` passes 8 tests against the development stack, twice in a row, and `npm run e2e:setup` passes its one test.
- What changed:
  - `/admin/login` with the password, the code from the app or a recovery code, and the first setup with QR code and recovery codes (`features/login`).
  - `npm run e2e:setup` completes a real setup and three logins in a Compose project of its own (`ncm-setup-test`, port 8443), and removes it afterwards. CI runs it after the other browser tests. The CI step itself has not run yet.
  - nginx's 429 page now gives a clear message (`lib/rateLimit.ts`).
  - `WithSession` holds the loading and error screens that were in `ProtectedRoute`.
  - Passwords and codes that were sent are dropped from the browser's query cache as soon as the form is gone.
  - New package, approved: qrcode.react 4.2.0.
- Checked in Chromium, with the Content-Security-Policy unchanged:
  - Day and Night mode at 1280 and 360 pixels wide, with invented data: no browser errors, no sideways scrolling, and a QR reader could read the QR code in all four.
  - With the keyboard only: login, both kinds of code, the setup, and the message after pressing Back on the recovery codes.
  - Through the Vite dev server, against the throwaway stack: a real setup, a reload and a second login. Both cookies work there. The QR secret is asked for once, also in React's StrictMode.
  - A real 429 from nginx shows the message.
- Checked in the browser test: a forged `X-Forwarded-For` doesn't avoid the login pause (A2.1 AC14).
- Not checked: Safari, Firefox and a real phone.
- ⚠️ Owner:
  - Your first Admin still waits for its setup: see "Needs owner" in TASKS.md. After it, you land on the home page, which looks the same as for a guest until T10 adds the first Admin page.
  - There is no "Log out" button yet. An Admin's login ends by itself (A2.1 AC5).
  - The build now warns that the JavaScript file is larger than 500 kB. It's only a warning.
- Reused: `Form`, `TextField`, `Panel`, `Dialog`, `useSchemaForm`, `useSession`, `readProblem`.

## 2026-12-28 — T9 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (309 backend tests, 48 frontend tests). The Docker stack was rebuilt, and `npm run e2e` passes 8 tests (no new pages).
- What changed:
  - `GET /api/v1/admin/external-service-keys` and `PUT /api/v1/admin/external-service-keys/{name}`. No answer contains a value.
  - `ExternalServiceKeyService` checks the caller itself: a fully logged-in Admin to list, and a code from the last 10 minutes to change a key.
  - The audit table has `admin_id` (V3 in `ncm_config`), taken from the session.
- Changed tests: the existing key and email tests now change keys as a logged-in Admin. Every email in them is still sent with nobody logged in, so they also show that sending needs no Admin. The audit test expects the extra column. No check was removed.
- Proved, by breaking `ExternalServiceKeyService` on purpose and restoring it (same checksum afterwards):
  - Without both checks, 3 tests fail: `AC16_theServiceItselfRefusesEveryoneButAFullyLoggedInAdmin`, `AC17_changingAKeyNeedsACodeFromTheLast10Minutes` and the endpoint list test (AC7).
  - With only the Admin check on changing a key, `AC17_changingAKeyNeedsACodeFromTheLast10Minutes` fails.
- Checked in a throwaway PostgreSQL container: V3 keeps an old audit row without an Admin, refuses a new one, and survives a dump and restore.
- Checked on the real stack: V3 was applied, and a guest gets 401. Changing a key there as an Admin was not tried, because the owner's first Admin still waits for its setup. T10's browser test covers it.
- The "until then" note in ARCHITECTURE §6 and the key follow-ups in TASKS.md were already removed in T0, so neither needed a change.
- Reused: `AccessRules`, `AccountSessions.currentAccount()`, `SecretValue`, `TestLogin`.

## 2026-12-28 — T10 (sprint A2.1 + A2.2)
- Result: done, except for the real email, which needs the owner. `./mvnw verify` passes (309 backend tests and 1 skipped, 61 frontend tests). `npm run e2e` passes 8 tests, and `npm run e2e:setup` passes its one test.
- What changed:
  - `/admin/external-service-keys` (`features/external-service-keys`), where an Admin now lands after logging in.
  - A "Log out" button for Admins at the top of every page.
  - `SecondFactorForm`, `TotpCodeField` and `useEnterSecondFactor` moved from the login feature to the shared folders. The choice between app code and recovery code is now `SecondFactorChoice`.
  - `TextField` has `isMasked`, for secrets that aren't logins.
  - `RealEmailTest` sends one real email with an attachment. It runs only if its three environment variables are set, so `./mvnw verify` and CI report it as skipped.
- Changed tests: the login tests expected the home page after a login. They now expect the keys page.
- Checked on the real stack by `npm run e2e:setup`, with made-up values: setting a key, the code dialog, the value being gone from the page and the API's answer, and logging out. The answer that a code is too old was simulated there, because waiting 10 minutes takes too long. The code and the second request were real, and T9's tests cover the 10 minutes.
- Checked in Chromium with invented data: Day and Night mode at 1280 and 360 pixels wide, and the whole flow with the keyboard only.
- `RealEmailTest` was run once with a made-up key and example.com addresses. SMTP2Go refused it (HTTP 403), and the test showed the reason. No email was sent.
- Not checked: Safari, Firefox, a real phone, and the browser's own "save password" question. The page has no password field that could cause it.
- ⚠️ Owner:
  - The real email with an attachment is still open. The exact steps are under "Needs owner" in TASKS.md.
  - `RealEmailTest` takes the API key from an environment variable. ARCHITECTURE §8.1 says External Service Keys aren't environment variables. That still holds for the app: only this test does it, in your own shell. Its variables aren't in `.env.example`, so nobody is led to save the key in a file.
- Reused: `Form`, `TextField`, `Panel`, `Dialog`, `ProtectedRoute`, `useSession`, `readProblem`, `IntegrationTest`, `TestLogin`.

## 2026-12-28 — T11 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (351 backend tests and 1 skipped, 61 frontend tests). The Docker stack was rebuilt, V9 and V10 were applied to the development database, and `npm run e2e` passes 8 tests (no new pages).
- What changed:
  - `user_account` and `one_use_link` (V9), and nine email templates (V10).
  - `OneUseLinkService` creates and uses up links, `AccountEmailService` sends every email about accounts, and `UserAccountService` creates Users. Expired links are deleted every night.
  - The backend now gets `NCM_DOMAIN`, and refuses to start if it isn't just a domain.
- No endpoint uses these yet: T12 to T18 do. Which email goes to whom, and what a visitor sees if one can't be sent, is up to those tasks.
- Tests send nothing: SMTP2Go is replaced in all of them. How the emails look in a real inbox is not checked. That is part of T20's inbox checks.
- ⚠️ Owner:
  - Please read the texts in `V10__create_account_email_templates.sql`. Admins can't edit templates until A2.7.
  - Check that click tracking is off in SMTP2Go: see "Needs owner" in TASKS.md.
  - The spec says that a new link cancels the old one only for password resets. Email changes and Admin invitations do it too, because that is safer. See the spec's §6.
- Reused: `EmailService`, `SecretValue`, `Sha256`, `EmailAddresses`, `AccountName`, `TestLogin`, `TestAdmins`.

## 2026-12-28 — T12 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (383 backend tests and 1 skipped, 61 frontend tests). The Docker stack was rebuilt, and `npm run e2e` passes 8 tests (no new pages).
- What changed:
  - `POST /api/v1/sign-up/link` and `POST /api/v1/sign-up/complete` (`SignUpService`). The pages come in T15.
  - `BackgroundEmailService` sends an email after the request is answered. T14 uses it too.
  - `AccountSessions.signIn` now counts as entering the password at that moment. Only the sign-up uses it.
  - Emails about accounts go to the address as it is saved, not as typed.
  - Two sign-ups for one address at the same moment no longer cause a 500 or write the address to the log.
  - nginx's login limit also covers the sign-up paths.
- Changed tests: `AccountEmailServiceIntegrationTest` uses two new shared helpers, `TestEmailKeys` and `LinkTokens`. No check was removed.
- Checked on the real stack:
  - nginx answers 429 after about 20 quick sign-up requests.
  - A sign-up request gets 202 although no SMTP2Go keys are set, and the log shows the failure without the address. An unknown link gets `LINK_INVALID`.
  - Nothing was sent to SMTP2Go. The two links this made were deleted.
- Not checked on the real stack: a complete sign-up, because it needs a real email. The integration tests cover it.
- ⚠️ Owner: should NCM limit how many sign-up emails one address can get? See "Needs owner" in TASKS.md.
- Reused: `AccountEmailService`, `OneUseLinkService`, `UserAccountService`, `NewPasswordService`, `AccountSessions`, `ExceptionSummary`, `TestLogin`.

## 2026-12-28 — T13 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (417 backend tests and 1 skipped, 61 frontend tests). The Docker stack was rebuilt, V11 was applied to the development database, and `npm run e2e` passes 8 tests (no new pages).
- What changed:
  - `POST /api/v1/login` for Users. The part it shares with the Admin login is now `PasswordLoginProvider`.
  - 2FA codes by email (`EmailCodeService`, V11), sent by `POST /api/v1/login/email-code`.
  - Four endpoints under `/api/v1/account/two-factor` that turn on TOTP and email codes (`UserTwoFactorService`). Turning a method off comes with the account page's endpoints in T16.
  - The access rules, the owed login step and `GET /api/v1/session` count email codes as 2FA (`TwoFactorService`).
  - Everything under `/api/v1/account/` also needs a User at URL level.
- Tests that T6 couldn't write were added: with the same email in both, neither password opens the other account; `/login` answers an Admin's address like an unknown one; a User login ends an Admin's session in that browser.
- Changed tests: the session tests expect the new field `secondStepMethods`. No check was removed.
- The equal time of refused logins is tested by checking that a password hash is always compared, not by measuring time.
- The new endpoints have no `@WebMvcTest` (ARCHITECTURE §10). Integration tests cover their 400, 401, 403, 422 and 502 answers, because the checks are in the service and the URL rules.
- Checked on the real stack: an unknown address gets `PASSWORD_WRONG`, a guest gets 401 on the new endpoints, nginx answers 429 after about 20 quick requests to `/api/v1/account/two-factor/totp`, and the log holds none of the addresses used.
- Not checked on the real stack: a User's login and an emailed code, because creating a User there needs a real email. The integration tests cover both. Nothing was sent to SMTP2Go.
- ⚠️ Owner: the open question about a limit of emails per address now also mentions 2FA codes. See "Needs owner" in TASKS.md.
- Reused: `PasswordLoginFilter`, `SecondFactorProvider`, `LoginPauseService`, `TotpService`, `AccountEmailService`, `AccountSessions.addCodeFactor`, `TestAdmins`, `TestLogin`.

## 2026-12-28 — T14 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (448 backend tests and 1 skipped, 61 frontend tests). The Docker stack was rebuilt, and `npm run e2e` passes 8 tests (no new pages).
- What changed:
  - Three endpoints under `/api/v1/password-reset` (`PasswordResetService`, `AccountPasswordService`). The pages come in T15.
  - `UserAccountService.changePassword` also cancels a requested email change. T16 uses it too.
  - nginx's login limit also covers the password reset paths.
- Decided: a reset ends the password pause only for the internet address that completed it, and never the pause after wrong 2FA codes. Reasons are in the spec's §6.
- The equal answers are tested by comparing status and body, and by holding the email back until the answer has arrived. Time isn't measured.
- Checked on the real stack: an unknown address gets 202 on both requests, an unknown link gets `LINK_INVALID`, nginx answers 429 after about 20 quick requests, and the logs don't hold the address used.
- Not checked on the real stack: a complete reset, because it needs a real email. The integration tests cover it. Nothing was sent to SMTP2Go.
- ⚠️ Owner:
  - Someone who can read a User's email can reset the password and also get the email code, even if the User has an authenticator app. See the question under "Needs owner" in TASKS.md.
  - The open question about a limit of emails per address now also covers password resets as built.
- Reused: `BackgroundEmailService`, `AccountEmailService`, `OneUseLinkService`, `NewPasswordService`, `LoginPauseService`, `AccountSessions.endAll`, `TestUsers`, `TestAdmins`, `TestLogin`.

## 2026-12-28 — T15 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (448 backend tests and 1 skipped, 111 frontend tests). `npm run e2e` passes 8 tests and `npm run e2e:setup` passes 5.
- What changed:
  - Pages for sign-up, User login, and password reset for Users and Admins, and the popup that offers 2FA after sign-up. The home page offers guests "Log in" and "Sign up". Users get the "Log out" button.
  - `SecondFactorChoice` shows only the methods the account has, now also email codes.
  - The parts that several features need moved to `components/`, `hooks/` and `lib/formRules.ts`.
  - Each page except the home page is loaded when it is first opened. The largest JavaScript file is now 464 kB. The Content-Security-Policy is unchanged.
- Browser tests of complete sign-ups, both kinds of 2FA, and User and Admin resets run in the `e2e:setup` stack. A small server there (`emailStandIn.ts`) takes the place of SMTP2Go. Nothing was sent to SMTP2Go. The folder `e2e/admin-setup` is now `e2e/empty-stack`.
- The account tests wait 8 seconds before each test. Without that, they reach nginx's login limit.
- Changed tests: the Admin login and keys page tests now say which 2FA methods the Admin has, and share helpers in `src/testing`. No check was removed.
- Checked in Chromium, in Day and Night mode, at 1280 and 360 pixels wide, and by keyboard, with invented API answers.
- Not checked: Safari, Firefox, a real phone, a screen reader, a real inbox (T20).
- My mistake, repaired: a cleanup option in the setup test also removed the images `ncm-backend` and `ncm-nginx`, which the development stack shares. The option is gone and the images were rebuilt. The containers and the database weren't affected.
- ⚠️ Owner: the design of these pages is mine (spec §3.2). Please look at them.
- Reused: `Form`, `TextField`, `Dialog`, `Panel`, `WithSession`, `AuthenticatorAppSetup`, `RecoveryCodesPanel`, `SecondFactorForm`, `useStayOnPage`.

## 2026-12-28 — T16 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (498 backend tests and 1 skipped, 111 frontend tests). The Docker stack was rebuilt, V12 was applied to the development database, `npm run e2e` passes 8 tests and `npm run e2e:setup` passes 5 (no new pages).
- What changed:
  - Endpoints under `/api/v1/account`: read the account, change password, phone number, Night mode and email, delete it (`OwnAccountService`, `EmailChangeService`), and turn off TOTP or email codes. The page comes in T17.
  - V12: the Night mode setting and one more email template.
  - `AccountEmailService` now turns a missing External Service Key into `EMAIL_NOT_SENT` for every email about accounts. Before, only 2FA codes did that.
  - nginx's login limit also covers the email change, the password change and the deletion.
- Decided, with reasons in the spec's §6:
  - Confirming a new email needs a login as the User who asked. A link sent to a mistyped address can't be used to take over the account.
  - An address that already has an account isn't revealed: only that mailbox gets an email about it.
  - Without the notice to the old address, the change isn't started.
- Changed tests: the test for a missing key expects the new log text, and the email change test makes its link itself. No check was removed.
- Checked on the real stack: guests get 401 or 403 on the new paths. nginx answers 429 after about 20 quick requests to delete the account, change the password or confirm an email, and doesn't limit reading the account, the phone number or Night mode.
- Not checked on the real stack: these changes as a logged-in User, because creating one needs a real email. The integration tests cover them, and T17's browser tests will. Nothing was sent to SMTP2Go.
- ⚠️ Owner:
  - Please read the text of the new email in `V12__add_account_changes.sql`.
  - Someone whose old address no longer exists can still change it only if SMTP2Go accepts the notice to the old address. I don't know how SMTP2Go answers for an address it has blocked.
  - New question in TASKS.md: a limit of emails for email changes.
- Reused: `OneUseLinkService`, `BackgroundEmailService`, `NewPasswordService`, `AccountSessions.endOthers` and `endAll`, `getSignUpStatus`, the access rules, `TestUsers`, `TestLogin`.

## 2026-12-28 — T17 (sprint A2.1 + A2.2)
- Result: done. `./mvnw verify` passes (498 backend tests and 1 skipped, 157 frontend tests). The Docker stack was rebuilt, `npm run e2e` passes 8 tests and `npm run e2e:setup` passes 10.
- What changed:
  - `/account`: change the email address, phone number, password and 2FA methods, and delete the account. `/account/confirm-email` for the email change link, `/account/deleted` after a deletion, and "Your account" in the header.
  - The recent-code dialog of the keys page now also asks for a password, and is shared (`useRecentLogin`, `useSensitiveAction`, `RecentLoginDialog`). The 2FA popup after sign-up uses it too, for a popup that was left open for long.
  - Night mode is saved to a User's account.
  - The parts that several features need moved to `components/` and `hooks/`.
  - Closing a dialog now returns the focus to the button that opened it, also if the dialog starts in a field. The new `isBusy` of `Button` keeps the focus while an action runs.
  - The data of one User's account is forgotten when that login ends, so the next User in the same browser never sees it.
- Changed tests: the Night mode tests wait until the visitor is known, because the switch works only then. The helper `fill` looks only for input fields. The steps that both browser test files need are in `steps.ts`. No check was removed.
- Browser tests on the separate stack: password change, email change in a logged-out browser, both 2FA methods on and the app off again, deletion, and Night mode on a second browser with every theme since the page load recorded.
- Also checked once on the separate stack, by really waiting 10 minutes: a password change that asked for the password (first a wrong one, then the right one) and a deletion that asked for an emailed code. Both finished by themselves. This test isn't kept, because it takes too long.
- Checked in Chromium with invented API answers: Day and Night mode, 1280 and 360 pixels wide, and by keyboard.
- Not checked: Safari, Firefox, a real phone, a screen reader, a real inbox (T20).
- Known and left: after turning the app off, its button is gone, so the focus isn't on a button. The recovery codes on the account page can be lost by pressing "Log out" while they are shown, as after sign-up. The User can set up the app again for new ones.
- ⚠️ Owner:
  - The design and texts of these pages are mine (spec §3.2). Please look at them.
  - The browser keeps a copy of the account's Night mode setting for the first screen (spec §6). ARCHITECTURE §9.2 keeps server data only in TanStack Query. I read this copy as a display setting, like the theme that was already kept there. Without it, a Night mode User would see a flash of Day mode.
- Reused: `Form`, `TextField`, `Dialog`, `Panel`, `NewPasswordFields`, `TotpSetup`, `EmailCodesSetup`, `RecoveryCodesPanel`, `SecondFactorChoice`, `PasswordPanel`, `LinkRefusedPanel`, `useLinkToken`, the SMTP2Go stand-in.

## 2026-12-28 — T18 (sprint A2.1 + A2.2)
- Result: done (A2.2 AC6, AC7 except station tokens, which are T19). `./mvnw verify` green: 553 backend tests + 1 skipped (`RealEmailTest`), 174 frontend tests. Docker stack rebuilt and healthy. `npm run e2e` 8 passed, `npm run e2e:setup` 10 passed, now with an invitation, an Admin's email change and a removal, with emails caught by the stand-in.
- What changed: endpoints for Admins to list, invite, change and remove Admins, and to search, suspend, unsuspend and restore Users. V13 adds a removed mark and "password was chosen" to `admin_account`, a link purpose for an Admin's email change, and one email template. New pages `/admin/invitation` and `/admin/confirm-email`, because their links must open something now. The management pages come in A2.7. All choices are in spec A2.2 §6.
- An invited Admin chooses their password once: the setup asks for a new one only if the password was given to them, as for the first Admin.
- Security: two Admins can't remove each other at the same moment (tested with a removal that waits for the other's lock). Every access rule now also checks that the account isn't removed, suspended or deleted, because a login at that same moment could leave a session behind.
- User search is a POST: nginx's log format was checked in the running container, and it writes the full address of every request, including the part after `?`.
- Adapted tests: `AccountEmailServiceIntegrationTest` (an invitation now belongs to an account, not an address), `OneUseLinkServiceIntegrationTest` (a second purpose needs a new address), `EndpointProtectionTest` (accepting an invitation is public), `AdminLoginPage.test` and `LogOutButton.test` (the setup first loads what it needs; the error text changed with it).
- Checked in Chromium with invented API answers: both pages in Day and Night mode, 1280 and 360 pixels wide.
- Not checked: Safari, Firefox, a real phone, a screen reader, a real inbox (T20). The 10-minute rule was tested with an old code, not by waiting.
- ⚠️ Owner:
  - The texts and design of the two pages, and of the email `admin-email-change-notice` (V13), are mine. Please look at them.
  - NCM doesn't record which Admin suspended or restored a User, or invited, changed or removed an Admin. The spec doesn't ask for it. Only changes to External Service Keys have an audit. Consider one for A2.7.
- Reused: `OneUseLinkService`, `AccountEmailService`, `NewPasswordService`, `AccountSessions`, `PasswordPanel`, `SecondFactorPanel`, `NewPasswordFields`, `LinkRefusedPanel`, `useLinkToken`, the SMTP2Go stand-in.

## 2026-12-28 — T19 (sprint A2.1 + A2.2)
- Result: done (A2.2 AC7 for station tokens, AC21 to AC23). `./mvnw verify` green: 586 backend tests + 1 skipped (`RealEmailTest`), 177 frontend tests. Docker stack rebuilt and healthy. `npm run e2e` 8 passed, `npm run e2e:setup` 10 passed.
- What changed: token logic for browsers signed in with a callsign (`StationTokenService`, `StationCookie`, V14), the visitor `STATION` in the session answer, `POST /station/sign-out`, and endpoints for Admins to find and revoke tokens. All choices are in spec A2.2 §6.
- What visitors can reach: no endpoint issues a token, so nobody can be a station yet. A2.5 calls `StationTokenService.signIn(callsign)` after its own checks, and `endAll(callsign)` when a User claims a Station.
- "Log out" is now shown only to Users and Admins, because it wouldn't sign a station out. Stations get their own button in A2.5.
- The check of the sort field moved from the User search to `SortRules`, so both searches share it. Its error text now says "This list" instead of "Users".
- Checked on the real stack with a temporary row in `station_token`, removed by its own sign-out: station recognized, cookie renewed for 400 days, 401 on account and Admin paths, 403 without a CSRF token, guest after the sign-out, and neither token nor callsign in the container logs.
- Adapted tests: `EndpointProtectionTest` (signing a station out is public). `smoke.spec.ts` failed once: since T15 its search for the heading "NCM" could also find "Sign into NCM", depending on timing. It now looks for exactly "NCM".
- Not checked: the station cookie in a real browser, because nothing issues one yet. Revoking was tested only in integration tests, not on the real stack.
- ⚠️ Owner:
  - After a User or Admin logs out, a browser that was signed in with a callsign is that station again. Spec §3.4 lists what ends a token, and a login or logout isn't on that list.
  - As noted for T18, NCM doesn't record which Admin revoked a token. Consider an audit for A2.7.
- Reused: `Sha256`, the access rules, the search pattern of `UserManagementService`, `TestLogin`, `CsrfToken`.

## 2026-12-28 — T19a (sprint A2.1 + A2.2)
- Result: done (A2.2 AC24, new; changes AC12). `./mvnw verify` green: 602 backend tests + 1 skipped (`RealEmailTest`), 179 frontend tests. Docker stack rebuilt and healthy. `npm run e2e` 8 passed, `npm run e2e:setup` 11 passed.
- Owner decisions recorded (approved 2026-12-28): AC24 (authenticator app after a password reset), and AC25 (limit of emails per address, also for email changes), which T19b builds. Both are in spec A2.2 §4 and §5. The three answered questions are removed from "Needs owner".
- What changed: a password reset of a User with an authenticator app also stores that the next login needs the app (V15). Until a login with the app or a recovery code, email codes are neither offered, sent nor accepted. The login page says why and what to use instead. All choices are in spec A2.2 §6.
- Every place that sends or accepts an email code was checked: the login code request, the second login step, the choice of methods, and turning email codes on. The second step is also what confirms sensitive changes. In this state no 2FA method can be turned on, changed or turned off, and the account can't be read, changed or deleted.
- Security: a login with an emailed code at the same moment as the reset could leave a session behind that already has a code. The access rules now refuse it until the app is used.
- Proved: with the check at the second step removed, a code sent before the reset was accepted. With the check in the access rules removed, such a leftover session worked. Two tests failed as they should. Both checks are back.
- Changed tests: `SessionControllerTest`, `ProtectedRoute.test` and `mockedApi.ts` have the new field `areEmailCodesBlocked`. No check was removed. The new browser test failed once because it reached nginx's login limit. It now waits longer between its steps.
- Checked in Chromium with invented API answers: the new text in Day mode (1280 pixels wide) and Night mode (360 pixels wide).
- Not checked: Safari, Firefox, a real phone, a screen reader, a real inbox (T20).
- ⚠️ Owner:
  - New question in TASKS.md: a User who has lost both the app and the recovery codes can't log in after a reset, and NCM offers them nothing. Before this task, email codes still helped a User who had them on.
  - The text on the login page is mine. Please look at it.
- Reused: `TotpService`, `RecoveryCodeService`, `AccessRules`, `LoginRules`, `SecondFactorPanel`, the SMTP2Go stand-in, the steps of the browser tests.

## 2026-12-28 — T19b (sprint A2.1 + A2.2)
- Result: done (A2.2 AC25). `./mvnw verify` green: 637 backend tests + 1 skipped (`RealEmailTest`), 180 frontend tests. Docker stack rebuilt and healthy. `npm run e2e` 8 passed, `npm run e2e:setup` 11 passed.
- Owner decisions (approved 2026-12-28) are in spec A2.2 §5: the limits per address, and that email changes count too.
- What changed: NCM counts sign-up, password reset, 2FA code and email change emails per address (V16, `EmailLimitService`) and sends none over the limit. All choices are in spec A2.2 §6.
- The counter of the login pause wasn't reused: it starts its time again at every attempt, so someone who logs in every 50 minutes would run out of codes.
- When the login page is told that there were too many codes, it shows the field for the last code. Before, a User who opened the page again couldn't have entered it.
- Proved, each by breaking the code: with counting split into two statements, 20 requests at the same time went over the limit. With the code made before the check, the last code stopped working. Without joining Unicode forms, two spellings of one address counted separately. The tests failed as they should, and all three are back.
- Not checked: the limits on the real stack or in a browser (only in integration tests with real parallel requests, and in the login page's component test). No test-only setting exists: the browser tests stay under the limits.
- ⚠️ Owner, nothing blocks:
  - Someone who types another person's address three times can stop new emails of that kind to it for up to an hour. The links already sent keep working for their normal time (15 minutes for a reset).
  - Additions such as `name+1@gmail.com` are different addresses for NCM, so each has its own limit, although they reach one inbox. NCM can't know every provider's rules. nginx's limit per internet address still applies.
  - The text of the error is mine. Please look at it.
- Reused: the one-statement counting of `LoginAttemptRepository`, `Sha256`, `EmailAddresses`, `BackgroundEmailService`, the nightly job pattern, `ProblemMessage`.

## 2026-12-28 — T19c (sprint A2.1 + A2.2)
- Result: done (A2.2 AC26, new). `./mvnw verify` green: 656 backend tests + 1 skipped (`RealEmailTest`), 180 frontend tests. Docker stack rebuilt and healthy. `npm run e2e` 8 passed, `npm run e2e:setup` 11 passed.
- Owner decisions (approved 2026-12-28): the record of Admin actions, its rule in ARCHITECTURE §8, and how an Admin will help a User who lost both the app and the recovery codes. The last one is built in A2.7 and must be there before NCM goes public. The question is gone from "Needs owner".
- What changed: every state-changing Admin action is saved with the Admin who did it, in the same transaction (V17, `AdminActionService`). This answers the remarks of T18 and T19 that NCM keeps no such record. The full list of what is and isn't recorded, with reasons, is in spec A2.2 §6.
- External Service Key changes keep their existing audit table, because it is in the other database and already meets AC26.
- Proved, each by breaking the code: a new Admin endpoint without a record and a removed record both failed `AdminActionRecordTest`. With the record in a transaction of its own, a refused setup left a record behind, and two tests failed. All of it is back.
- Changed tests: three test classes that call the stored half of an Admin action directly now say which Admin does it. `FirstAdminServiceIntegrationTest` passes one more service. No check was removed.
- Limits of `AdminActionRecordTest`: it looks at endpoints, and only at whether some record is written, not whether it is the right kind. The integration tests check kind and Admin for each action. The first Admin and recovery codes don't come from such an endpoint and have their own tests.
- Checked on the real stack: in the database of `npm run e2e:setup`, each Admin action of the browser tests had its record (first Admin, setup, invitation, email change, removal, recovery codes). Suspending, unsuspending and restoring Users and revoking tokens were checked only in integration tests.
- Actions from before V17 have no record, including the creation of the development system's first Admin.
- ⚠️ Owner, nothing blocks:
  - A revoked station token is recorded by its ID. The token is deleted, so nobody can see later which callsign it had. If you want that, the record would have to hold the callsign.
  - The app can't change or delete a record. Someone with the database's own administrator password still can.
- Reused: the append-only pattern of `external_service_key_change`, `AccountSessions`, the pattern of `EndpointProtectionTest`, `TestLogin`.

## 2026-12-28 — T20 (sprint A2.1 + A2.2, final check)
- Result: done, except the checks in a real inbox (TASKS.md, "Needs owner"). `./mvnw verify` green: 656 backend tests + 1 skipped (`RealEmailTest`), 181 frontend tests. Docker stack rebuilt and healthy. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed.
- Bugs found and fixed:
  - Postgres wrote the row's values into its log when a unique address was used twice at the same moment, and the full statement for any error. Its log now holds neither (`docker-compose.yml`). The new test found the address in the log before the fix.
  - The browser's copy of the User's Night mode was removed only when the API answered after the logout. It is now removed at the logout itself. The new test failed without the fix. `theme.ts` moved from `app/theme/` to `lib/`, because a shared hook now uses it.
- Log check (A2.1 AC21): the last test of `npm run e2e:setup` searches the logs of all containers (backend, nginx, Postgres, the setup steps) for every value that the browser tests used: passwords, 2FA and recovery codes, authenticator secrets, link tokens, session and CSRF tokens, key values, email addresses and phone numbers. None was found. The log of the development stack holds no value from `.env` and no email address.
- Not covered by the log check: station tokens (no endpoint issues them; an integration test checks the backend's log), the log format of the production profile, and errors that no test causes. In the `dev` profile, unexpected errors are logged with their messages (ARCHITECTURE §8), which can hold personal data.
- Criteria: a script listed the tests by criterion, and the doubtful ones were read. New tests: the logs (A2.1 AC21), a login after a real restart of the backend (A2.1 AC4), every public page, the keys page and the account page at 320 pixels in both modes, and the login by keyboard (A2.1 AC22). Suspending a User is now also tried on a real stack (A2.2 AC7).
- Protection: a script listed all 39 endpoints with their access rules. Each matches the specs and the public list. The backend's security, login and account code was read as a whole. In the frontend, the session, theme, login and link code was read, but not every component.
- ARCHITECTURE §9.2: the approved exception for the Night mode copy. Nothing else changed there.
- No unused code, CSS classes, tokens, leftover files or TODOs from this sprint were found.
- Statuses: A2.1 and A2.2 stay "in progress" in ROADMAP until the inbox checks and the first green CI run.
- Not checked: Safari, Firefox, a real phone, a screen reader, a real inbox, production.
- ⚠️ Owner:
  - Decide before NCM goes public: with IPv6, someone can change address and avoid the login pause. Options and advice are in TASKS.md, "Needs owner", step 8.
  - New follow-up: a login with the old password at the very moment of a password change can still start a session. Only accounts without 2FA are affected.
  - DOMAIN and spec A2.2 differ on two points, both listed as A2.5 follow-ups: one or two Stations per User, and what happens to a temporary Station that has been in a net. DOMAIN was not changed.
- Reused: the SMTP2Go stand-in, `callApi` and the steps of the browser tests, `useForgetLogin`.

## 2026-12-28 — three fixes postponed (documents only)
- Result: done. No code changed and no tests run.
- What changed: the owner postponed three fixes and wants them documented: the login pause with IPv6, a login at the moment of a password change, and the callsign in the record of Admin actions. They are in TASKS.md, "Postponed fixes", and wait for the owner's go-ahead. The first moved there from "Needs owner", the second from "Follow-ups".
- Next: the owner takes the steps in TASKS.md, "Needs owner", and says when to move on.

## 2026-12-28 23:33 — T0 (sprint A2.3 + A2.4)
- Result: done (documents only, no tests run).
- What changed: sprint branch; acceptance criteria, owner decisions and research in both specs; new TASKS.md; ROADMAP focus. The owner confirmed that all "Needs owner" steps of the last sprint are done, so A1.1, A1.2, A2.1 and A2.2 are set to done.
- Owner-approved document changes: ARCHITECTURE §1 (TomTom, what3words, libphonenumber), §4.1 (format checks in `util/validators`), §8 (deactivating a Station revokes its callsign tokens); DOMAIN (Station id, ham and GMRS links, unlicensed Stations); spec A2.2 (phone rule, end of a callsign token).
- The build order in spec A2.1 covers only A2.1 and A2.2. This sprint's order is in TASKS.md.
- ⚠️ Owner: get the special terms from TomTom and what3words in writing before entering real keys (TASKS.md, "Needs owner").

## 2026-12-28 23:40 — T1 (sprint A2.3 + A2.4)
- Result: done (A2.3 AC1, AC2). `./mvnw verify` green: 688 backend tests + 1 skipped (`RealEmailTest`), 181 frontend tests.
- What changed: `CallsignValidator` in `util/validators` (amateur, GMRS or either), and a rule in `ArchitectureTest` that keeps every `*Validator` class in that package. The ARCHITECTURE text was already added in T0.
- The validator expects a callsign as `Callsigns.normalize` writes it: small letters and spaces are invalid (AC1).
- Also corrected: the time of the T0 entry above.
- Reused: the pattern of the other rules in `ArchitectureTest`.

## 2026-12-28 23:50 — T2 (sprint A2.3 + A2.4)
- Result: done (A2.3 AC5, AC7, AC8: the file and its rows; the import itself is T3). `./mvnw verify` green: 720 backend tests + 1 skipped (`RealEmailTest`), 181 frontend tests.
- What changed: V18 (license tables, backups, staging tables, date of the last file); `LicenseFile` checks the zip, its checksums and the line counts; `LicenseRows` reads the fields; `LicenseStagingRepository` saves them with `COPY`. The PostgreSQL driver is now a compile dependency (approved).
- Field positions: the FCC's site refused the PDF again (HTTP 403), so I checked the positions against every row of the real 27 Dec files. Status, dates, callsigns, operator class, FRN, ZIP, state and PO box fit their fields in all but the known odd rows, first and last names agree with the entity name in all but 3 of 1.3 million, and every EN row has the callsign of its HD row. What isn't proved: that nothing in the 2026 PDF gives a field another meaning.
- Found in the real files: today 4 active GMRS licenses have a holder row with an extra `|`, not 7. Four more have extra fields only in the license row, after the fields NCM uses. A few streets contain tabs. Every active amateur license has amateur details.
- Reused: `CallsignValidator`, `IntegrationTest`, the pattern of `EmailRefusedException`.

## 2026-12-28 23:56 — T3 (sprint A2.3 + A2.4)
- Result: done (A2.3 AC4 to AC10, AC14; also AC13 in the service and "one failing doesn't stop the other" of AC3). `./mvnw verify` green: 746 backend tests + 1 skipped (`RealEmailTest`), 181 frontend tests.
- What changed: the download, the staging, the exchange with its backup and limits, the log, and the import lock (`service/license`, `dao/license`). Nothing starts an import yet; that is T4.
- Proved, each by breaking the code and restoring it: without the transaction, a refused import kept its changes and a reader saw an incomplete version (2 tests failed). Without the 10% limit, a file with 89 instead of 100 licenses was imported (1 failed). Without the lock, a second import started (1 failed).
- `RestClients` now makes the SMTP2Go client and the FCC client, so the rules against redirects exist once. SMTP2Go's behavior didn't change.
- Not tested with a file: "the saved rows don't match the rows read" (AC5). It needs a database that loses rows, so a unit test with a mocked repository covers it.
- Owner decisions recorded (2026-12-28): address lookups only in the US and its territories (spec A2.4 §5), the review tasks T16 and T17, and the rules for unattended work and dependencies (TASKS.md).
- Reused: `ExceptionSummary`, `applicationTaskExecutor`, the pattern of `EmailRefusedException` and `BackgroundEmailService`.

## 2026-12-29 00:13 — T4 (sprint A2.3 + A2.4)
- Result: done (A2.3 AC3, AC11 to AC13, AC15). `./mvnw verify` green: 763 backend tests + 1 skipped (`RealEmailTest`), 181 frontend tests. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed.
- What changed: `FccLicenseTask` (weekly and at startup), `POST /api/v1/admin/fcc-license-imports`, the email to Admins (`AdminNoticeService`, V19), and the setting `NCM_FCC_IMPORT_WHEN_EMPTY`. The API client is regenerated. `ConflictException` can now have its own code.
- Real import on the local stack, from the FCC: 821,858 amateur licenses (41 seconds) and 492,586 GMRS licenses (15 seconds, 4 marked damaged). Both numbers match the Active rows of the file. In a separate stack with the same code, the backend stayed healthy and answered within 0.25 seconds during the import. It used at most 824 MB, the FCC file in `/tmp` included, and Postgres 711 MB at the last measurement.
- Second import: both files were skipped as the same. Shown in that separate stack, by emptying one table by hand and restarting the backend. It has been removed.
- Bug found by the real import: the FCC answers 403 to Java clients that ask for a compressed answer, which Spring does by default. No test with a stand-in could show that. `RestClients` no longer asks for one, which also applies to SMTP2Go.
- ⚠️ Owner:
  - Because of that bug, the development stack sent two real emails to its Admin on 2026-12-29 at 00:02 ("The import of Amateur licenses failed", and the same for GMRS). You can ignore them. This shouldn't have happened: the first real import should have run in a stack without real emails.
  - The text of the email is mine. Please look at it.
  - If the FCC refuses NCM again after a change on its side, the Admins get the email and the old data stays.
- Not checked: a weekly run at its real time (only the schedule, by test), the endpoint on the real stack (only in integration tests), production.
- Reused: `AdminActionService`, `EmailService`, `ExceptionSummary`, `TestLogin`, `TestAdmins`, `TestAdminActions`, the query for Admins with a completed setup.

## 2026-12-29 00:23 — T5 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC1). `./mvnw verify` green: 765 backend tests + 1 skipped (`RealEmailTest`), 182 frontend tests. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed.
- What changed: two more names in `ExternalServiceKeyName`, their texts on the page, and the regenerated API client. Storage, encryption, audit and the check for a recent code don't depend on the name of a key, so nothing else was needed.
- `AC7_listsEveryAllowedKeyWithoutItsValue` now expects four keys instead of two, because the list grew.
- Reused: everything of the SMTP2Go key.

## 2026-12-29 00:37 — T6 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC2 to AC4). `./mvnw verify` green: 848 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed.
- What changed: `GridSquareValidator`, `What3WordsValidator`, `PhoneNumberValidator`, `@ValidPhoneNumber` for requests, and `util/PhoneNumbers`, which writes the international form. The old rule in `dto/account` is deleted.
- New dependency: `com.googlecode.libphonenumber:libphonenumber` 9.0.46 (owner approved), Google's library for phone numbers. It brings no other libraries. No specification for valid numbers of every country can be met without it.
- Existing tests changed, only because the owner replaced the phone rule (spec A2.4 AC3, AC4): numbers such as `+1 555 123 4567` and `555-0100` aren't valid, and valid ones are now saved as `+1 402-555-0100`. The checks themselves stayed.
- The page's own check is looser than before, so that a saved number with an extension can be saved again. NCM's answer shows at the field.
- ⚠️ Owner: the text for a refused number is mine: "Enter a valid phone number. Outside the US, start with + and the country code."
- Reused: the pattern of `CallsignValidator` and `EmailAddresses.normalize`, `showProblem`.

## 2026-12-29 00:40 — T7 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC8, and AC7 for the grid square and its centre). `./mvnw verify` green: 879 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests.
- What changed: `util/GridSquares` (both directions), `util/Coordinates` (makes and checks points), and `LocationDto` with a masked `toString`.
- New dependency: `hibernate-spatial`, already in ARCHITECTURE §1 and moved here from T11, because `LocationDto` needs its JTS `Point`. Spring Boot sets the version. It brings `jts-core` and `geolatte-geom`.
- The expected grid squares in the tests are published examples, not results of this code.
- Reused: `GridSquareValidator` in the tests.

## 2026-12-29 00:51 — T8 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC11, and AC12 for what a client can log; the log line for a failure comes with T9). `./mvnw verify` green: 915 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests.
- What changed: `TomTomClient` (address, cross streets, nearest address, nearest cross street), `LookupRequests` (one retry after HTTP 429, and failures without the client's exception), and stand-ins for the tests. Nothing uses the client yet.
- Proved, by breaking the code and restoring it: with the searched address logged on purpose, both tests of `GeocodingLogIntegrationTest` failed. With the client's exception logged, the test for an error answer failed. All loggers are on TRACE in these tests.
- Different from the plan: no logger is limited in `application.yml`. At TRACE, neither Spring nor the JDK client wrote the web address, so a limit would do nothing. The test guards it.
- Different from the plan: only the free-text search is used, not the structured one. The structured one needs one country per request, and the free-text one can search the US and its territories together.
- Not checked: any real answer of TomTom, the match score limit of 0.8, and how it treats `&` and `/` in a search. Its documentation doesn't say. See "Needs owner" 2.
- Reused: `RestClients`, the pattern of `Smtp2GoClient` and its test, `FccStandIn` (its server is now shared as `StandInServer`).

## 2026-12-29 00:55 — T9 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC7, AC10, AC12). `./mvnw verify` green: 940 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests.
- What changed: `What3WordsClient`, `GeocodingService` (one method per form) and `GeocodingResult`. Each failure is logged like this: "Geocoding failed: STREET_ADDRESS is SERVICE_UNAVAILABLE (HTTP 403)".
- Proved: with the typed location added to that log line on purpose, two tests of `GeocodingLogIntegrationTest` failed. Restored. The test now also covers what3words and the whole conversion.
- Not checked: any real answer of what3words.
- Reused: `LookupRequests`, `RestClients`, `ExternalServiceKeyService.requireKeyValue`, the validators, `GridSquares`, the transaction rule of decision 0003.

## 2026-12-29 00:59 — T10 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC9, and AC10 for wrong input). `./mvnw verify` green: 1003 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests.
- What changed: `LocationRouter` and `util/CoordinateTexts`, which reads decimal coordinates and degrees with minutes and seconds. There is no endpoint and no toast (owner's decision), so nothing calls the router yet.
- "Needs owner" 2 now names two more things to try with a real key: an address with a `/`, and one in Puerto Rico.
- Not checked: any real answer of TomTom or what3words (T15 and the owner).
- Reused: `GeocodingService`, the validators, Spring's `JsonMapper`.

## 2026-12-29 01:10 — T11 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC5, AC6). `./mvnw verify` green: 1010 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests.
- What changed: V20 with the `station` table and the two User links, the `Station` entity, and `License`, which is what a Station copies from the FCC. `ddl-auto: validate` accepts the geography column.
- Two hash columns show which licenses changed since they were last copied. The email address, phone number and other things a User will change later don't count as a change of the license.
- Reused: `LicenseType`, `Sha256`, `TestUsers`.

## 2026-12-29 01:17 — T12 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC13 to AC16, and AC18 for a new holder). `./mvnw verify` green: 1031 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests.
- What changed: `StationImportService.importStation`, `StationRecordService` (saves, one short transaction each), `LicenseAddressService` (looks up a license's address) and `StationLicenseRepository`. There is no endpoint: A2.5 is the caller.
- Proved: without the lock on the callsign, eight requests at the same moment made `AC14_requestsAtTheSameMomentGiveOneStation` fail with a version conflict. Restored.
- Reused: `GeocodingService`, `StationTokenService.endAll`, `Callsigns.normalize`, `LicenseType.allowsCallsign`, the test stand-ins.

## 2026-12-29 01:25 — T13 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC17 to AC21). `./mvnw verify` green: 1053 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests.
- What changed: `StationSyncService` (which Stations to deactivate, activate or update) and `StationUpdateService` (one Station). `LicenseImportService` starts it after the import. Only licenses that have a Station are read.
- Proved, by breaking the code and restoring it:
  - Without revoking tokens on deactivation, four AC18 tests failed.
  - With an aborted change that saves the new details anyway, two AC20 tests failed.
- ⚠️ Owner: please confirm "Needs owner" 5 and 6.
- Not checked: the time it takes with thousands of Stations. Each one is read on its own, and lookups run one after the other.
- Reused: `StationRecordService`, `LicenseAddressService`, the import lock, `ExceptionSummary`.

## 2026-12-29 01:32 — T14 (sprint A2.3 + A2.4)
- Result: done (A2.4 AC22, AC23). `./mvnw verify` green: 1066 backend tests + 1 skipped (`RealEmailTest`), 184 frontend tests.
- What changed: V21 with two email templates and one column on `station`, `StationNoticeService`, and the daily `StationNoticeTask`. `AdminNoticeService.sendToAdmins` now returns whether at least one Admin got the email.
- No real email was sent. The development stack has no Stations, so neither email can go out there.
- ⚠️ Owner:
  - The texts of both emails are mine. Please look at them (V21).
  - If more than 500 Stations fail in one week, the weekly email shows only the first 500. That can happen if TomTom doesn't answer or its key is missing.
- Reused: `AdminNoticeService`, `EmailService`, `StationRecordService`, the pattern of V19 and `FccLicenseTask`.

## 2026-12-29 01:42 — T15 (sprint A2.3 + A2.4)
- Result: done. `./mvnw verify` green: 1068 backend tests + 3 skipped (`RealEmailTest` and the two of `RealGeocodingTest`), 184 frontend tests. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed.
- Criteria: a script lists at least one named test for each of the 15 criteria of A2.3 and the 23 of A2.4.
- Whole chain: `WeeklyUpdateIntegrationTest` imports a license file, creates a Station, imports a changed file and checks the Station. The second test does the same while no address can be found. Both also check that the log has no callsign, name, address, coordinates or key.
- `RealGeocodingTest` was rehearsed only against the stand-in, with made-up keys. The lookups and the printed match scores work, and no key is printed. The exact commands are in "Needs owner" 2.
- Log check of the development stack, before and after the rebuild: no value of a password, key or email address in `.env`, no account address, no callsign, no coordinates, and none of 6000 sample names and streets.
- Development stack: rebuilt, volumes kept, V20 and V21 applied. It has no Stations, and its email log still has 4 rows, so nothing was sent.
- Endpoints: this sprint added only `POST /api/v1/admin/fcc-license-imports`. It is under the rule for Admin paths, and the service checks the Admin again.
- Unused code: a search by method name found only `LocationRouter` and `importStation`, which wait for A5 and A2.5.
- Documents: README (first download, geocoding keys), ROADMAP (A2.3 and A2.4 stay "in progress" until the review and the owner's checks). `.env.example` needed no change.
- Not checked: real answers of TomTom and what3words, a real weekly run, the update with many Stations, production.
- Reused: `FccStandIn`, `TestLicenseFile`, `TestGeocoding`, the pattern of `RealEmailTest`.

## 2026-12-29 01:52 — T16 (sprint A2.3 + A2.4)
- Result: done (review only, no code changed). `./mvnw verify` green: 1068 backend tests + 3 skipped.
- What changed: `REVIEW.md` has 8 findings, 2 medium and 6 low. Four were shown with temporary tests, which are removed; four were confirmed by reading the code.
- Most important: an Active license that can't be read completely deactivates its Station (1), and the weekly update can sign out the new holder of a callsign (2). Fix both before A2.5.
- Not checked: real answers of the FCC, TomTom and what3words, real emails, the update with thousands of Stations. The browser tests weren't run again.
- ⚠️ Owner: see "For the owner" in `REVIEW.md`: two effects of open question 5, no email when the FCC's file stays old, and whether NCM should catch up on a missed weekly run.

## 2026-12-29 02:30 — T17 (sprint A2.3 + A2.4)
- Result: done. `./mvnw verify` green before each of the six code commits, at the end 1089 backend tests + 3 skipped (`RealEmailTest` and the two of `RealGeocodingTest`) and 184 frontend tests. This last commit changes only documents, so it wasn't run again. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed.
- What changed: findings 1 to 3 and 5 to 8 of `REVIEW.md` are fixed, one commit each (7 and 8 share one). The commit of each is in `REVIEW.md`. Finding 4 is new behaviour and waits for the owner. No finding was rejected, but one suggested alternative was: importing unreadable licenses as damaged contradicts A2.3 AC7.
- Found while fixing finding 2: the same problem also existed when a join had already deactivated the Station that the update was about to deactivate. Fixed too.
- Proved, by removing each fix, running its tests and restoring it:
  - 1: without the check for unreadable licenses, the two AC19 cases failed. Without the check in `importStation`, the callsign got `NO_ACTIVE_LICENSE` and three tests failed.
  - 2: without each of the two conditions, its own AC18 test failed, because the new holder's token was gone.
  - 3: without the second look at the license, both tests failed.
  - 5: without the four limits, their four tests failed.
  - 6: without the new `catch`, three tests failed with the original exceptions.
  - 7: without closing the connection, its test failed. Finding 8 changes only comments.
- The limits of finding 5 come from the real files of 27 Dec 2026. I read only the end of each zip, which lists the sizes: the largest member is `HD.dat` with 241 MB.
- Development stack: rebuilt, volumes kept, V22 applied. It still has 821,858 amateur and 492,586 GMRS licenses, and its email log had 4 rows before and after, so nothing was sent.
- Java crashed four times during this task, inside its own compiler, once in the tests and three times in Maven. Repeating the command worked. For the last code commit I ran Maven with `MAVEN_OPTS=-XX:TieredStopAtLevel=1` in my own shell, which uses less of that compiler. No setting in the repository changed, and all checks ran.
- ⚠️ Owner: TASKS.md, "Needs owner" 7 to 11 are new: a missed weekly run, weekly lookups without a what3words key, a new address without a county, an old FCC file, and the Java crashes.
- Not checked: a real import with an unreadable license (the current files have none), a real key database that doesn't answer (only simulated), a hostile zip with a huge list of members, real answers of TomTom and what3words, production.
- Reused: the staging tables and `COPY` of the import, `LICENSE_DAMAGED`, `ConflictException`, `ExceptionSummary`, the test stand-ins.

## 2026-12-29 13:53 — T0 (sprint A2.5 + A2.6 + A2.7)
- Result: done (documents only, no tests run).
- What changed: sprint branch; acceptance criteria and owner decisions in the three specs; new TASKS.md; ROADMAP focus. All approved by the owner with the sprint plan.
- Owner-approved document changes: ARCHITECTURE §1, §8, §9.3, §9.7 and P7; DOMAIN (temporary and replaced Stations, open question 2); PRODUCT (claim method); specs A2.2 §3.4, A2.3 AC16, A2.4 AC17 and AC20.
- "Needs owner" of the last sprint: 5 and 6 are confirmed; 8, 9 and 10 are built in T1; 7 is not built (A2.4 §5, decision 13). 1 to 4 and 11 are still open.
- Vanity callsigns: read-only counts in the local license data show that only 22 of 160,154 people whose vanity license names a previous callsign still have that one active. So spec A2.6 no longer has a third claim.
- ⚠️ Owner: email bounces (TASKS.md, "Needs owner" 6).

## 2026-12-29 14:08 — T1 (sprint A2.5 + A2.6 + A2.7)
- Result: done. `./mvnw verify` green: 1100 backend tests (3 of them skipped), 184 frontend tests. No page or endpoint changed, so the browser tests weren't run.
- What changed: a Station with coordinates isn't looked up again without a what3words key; a changed address may have no county; a daily check tells Admins once when a license file is more than three weeks old (V23, `LicenseAgeNoticeService`).
- Reused: `AdminNoticeService`, `LicenseRepository`, the pattern of `StationNoticeTask`.
- Two of the three verify runs failed in `GeocodingLogIntegrationTest`, which this task didn't change. It is not a leak: the database pool writes "currently being filled" every 30 seconds, and the test forbids the word "filled" (from `filled.count.soap`). The third run passed without a change.
- ⚠️ Owner: may that test look for `filled.count` instead of `filled`? It would still find the made-up address. I left it alone, because tests aren't loosened without approval.

## 2026-12-29 14:21 — T2 (sprint A2.5 + A2.6 + A2.7)
- Result: done. `./mvnw verify` green: 1141 backend tests (3 of them skipped), 184 frontend tests. The API is unchanged, so the browser tests weren't run.
- What changed: a station token belongs to a Station or a temporary Station (V24, which empties `station_token`); temporary Stations with their form check, 7-day end and hourly cleanup. `StationRecordService` no longer needs its special cases for a callsign's new holder.
- Proved, and restored: without the check of the 7 days in the token query, `AC20_itEndsExactlySevenDaysAfterItWasCreatedAlsoWithoutTheCleanup` failed. Without the unique index, three AC19 tests failed, also the one with two simultaneous requests.
- Existing tests: the token tests now use real Stations, and AC21 (A2.2) checks the Station's ID instead of a callsign. Their other checks are the same.
- Left for T4 and T6: no endpoint creates a temporary Station yet.
- Reused: `CallsignValidator`, `Callsigns`, `StationCookie`, the insert pattern of `UserAccountRepository`.
- Builds: `GeocodingLogIntegrationTest` failed once more for the reason given under T1. Java crashed several times, also with `TieredStopAtLevel=1`, and in two crashes inside its garbage collector instead of its compiler. That makes a hardware fault more likely (TASKS.md, "Needs owner" 5).
- ⚠️ Owner: a non-ham callsign is also refused if it has the form of an FCC callsign once its hyphens are removed, for example `W1-AW`. AC18 refuses forms that look like an FCC callsign; decision 4 named only the whole callsign and its parts.

## 2026-12-29 14:31 — T3 (sprint A2.5 + A2.6 + A2.7)
- Result: done. `./mvnw verify` green: 1152 backend tests (3 of them skipped), 184 frontend tests. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed.
- What changed: `CurrentStationService` decides which Station a request acts as (AC9, AC11); the session answer has `stationCallsign`; a login ends the browser's callsign sign-in (AC12, first half).
- Existing test: `AC22_aLoginGoesBeforeTheStationWhichIsBackAfterTheLogout` (A2.2) checked the opposite of the approved AC12. It is now `A25_AC12_loggingInEndsTheStationWhichIsNotBackAfterTheLogout`.
- Left for T4: refusing a callsign sign-in while logged in (AC12, second half). Left for T5: claiming, and the saved choice between two Stations (AC10).
- Development stack: rebuilt, volumes kept, V23 and V24 applied. It has no Stations. Its email log has 5 rows; the newest is from 12:38, before this sprint, so nothing was sent.
- Reused: `AccessRules.user()`, `loginSessionStrategy`, `TestLogin`, `AuthenticatorApp`.

## 2026-12-29 14:55 — T4 (sprint A2.5 + A2.6 + A2.7)
- Result: done. `./mvnw verify` green: 1172 backend tests (3 of them skipped), 184 frontend tests. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed. After the browser tests, only a test and documents changed.
- What changed: the two public sign-in endpoints (AC14, AC15, AC18), refused while logged in (AC12, second half); a claimed Station is refused, also if the claim happens at the same moment; the limit of address lookups (`NCM_STATION_LOOKUPS_PER_DAY`, AC16); nginx's own limit for both paths.
- nginx, tried on the rebuilt development stack with 60 requests at once to both paths, without a CSRF token, so nobody was signed in: 41 reached the backend and 19 got 429. Signing out, the login and the session answer weren't limited at that moment.
- Left for T5: the nginx limit for claims (AC16). A claim must lock the Station with `StationRepository.lockActiveStation`. Left for T6: the pages.
- Both endpoints are on the lists of `EndpointProtectionTest` (public) and `AdminActionRecordTest` (not an Admin action, because they refuse whoever is logged in).
- Verify had to be repeated: `OneUseLinkServiceIntegrationTest` failed twice, because the database's clock is about 1 ms ahead (measured), and one more failed run wasn't examined, because its output was lost.
- Development stack: rebuilt, volumes kept. Email log 5 rows and no Stations, before and after.
- ⚠️ Owner: TASKS.md, "Needs owner" 7 (two tests that depend on timing) is new, and 5 (Java crashes) has news.
- Reused: `importStation`, `TemporaryStationService`, `AccountSessions`, the settings pattern of `EmailLogSettings`, nginx's login limit.

## 2026-12-29 15:15 — T5 (sprint A2.5 + A2.6 + A2.7)
- Result: done (backend). `./mvnw verify` green: 1223 backend tests (3 of them skipped), 184 frontend tests. `npm run e2e` 10 passed, `npm run e2e:setup` 14 passed.
- What changed: Users claim, release and switch between their Stations (AC1 to AC8, AC10); V25 saves the choice; deleting an account releases its Stations; nginx limits claims together with callsign sign-ins (AC16, last part).
- Proved, and restored: without the address check, nine tests failed, among them AC2 to AC5. Without ending the sign-ins, both AC6 tests failed. Without locking the Station, the AC6 test with a sign-in at the same moment failed, and so did the one with an account deleted during its claim.
- In those runs `neitherTheCallsignNorTheAddressIsLogged` failed too, only because the test tool prints the requests of failed tests. NCM's own log had none of these values.
- nginx, tried on the rebuilt development stack with 60 claims at once, without a login or CSRF token: 41 reached the backend and 19 got 429. Reading and releasing Stations weren't limited at that moment.
- Left for T7: the account page. Left for T9: erasing changed names, which don't exist yet.
- Development stack: rebuilt, volumes kept, V25 applied. No Stations and 5 rows in the email log, as before, so nothing was sent.
- Reused: `importStation`, `StationTokenService.endAll`, `lockActiveStation`, the attempt counter of the login pause, the existing test helpers. The test helper that waits for a lock moved to `TestStations`.

## 2026-12-29 15:21 — two tests that depended on timing
- Result: done. The owner approved it on 2026-12-29 ("Needs owner" 7, now removed). `./mvnw verify` green: 1223 backend tests (3 of them skipped), 184 frontend tests. Only tests changed.
- What changed: `GeocodingLogIntegrationTest` looks for `filled.count` instead of "filled", which the database pool also writes. `OneUseLinkServiceIntegrationTest` lets links expire at the app's current time instead of the database's.
- Proved, and restored: with the three words written to the log, all three tests of the first class failed. Without the check of the expiry time, `aLinkWorksOnlyForItsLifetime` failed for all three kinds of links.
- From now on, a failure of these tests is a real one.

## 2026-12-29 15:39 — T6 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC13, AC17). `./mvnw verify` green: 1223 backend tests (3 of them skipped), 201 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 16 passed. After verify, only browser tests, their configuration and documents changed; lint and type checks ran again.
- What changed: the sign-in popup of `signin-popup.png`, its button in the header, and the callsign with a "Sign out" button for signed-in stations.
- Looked at in screenshots: the popup in Day and Night mode, at computer and phone width. The header of a signed-in station only in Day mode at phone width, with a made-up session answer.
- Existing tests changed, because of the approved AC13: a guest now meets the popup first on the home page. So four browser tests choose "Browse NCM" first, and `AC11_aUserCanLogOut` expects the popup's "Log In" with a capital I.
- New browser tests: a licensed and a non-ham sign-in, only in the empty stack. Its log check now also looks for both callsigns.
- Development stack: rebuilt, volumes kept. No Stations and 5 rows in the email log, as before.
- Reused: `Dialog`, `Form`, `TextField`, `ButtonLink`, `useForgetLogin`. They got small options: a wide dialog, a form with its button beside the field, a field with a hidden label.

## 2026-12-29 15:50 — T7 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC1, AC5, AC7, AC8, AC10 on the page). `./mvnw verify` green: 1223 backend tests (3 of them skipped), 208 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 17 passed.
- What changed: the panel "Your Stations" on the account page, to claim, switch and release. The texts about deleting an account now mention the Stations.
- New browser test in the empty stack: a wrong and a right claim, the end of a callsign sign-in in another browser, switching, and releasing. Its log check now also looks for the callsigns and PO boxes used there.
- Looked at in screenshots: the panel in Day and Night mode at computer width and in Night mode at phone width, the address dialog in Day mode at phone width, and the release dialog in Night mode at computer width. The API's answers were made up for that, because nothing may be claimed on the development stack.
- Existing test: the one for the deletion dialog now also expects the text about the Stations.
- Development stack: rebuilt, volumes kept. No Stations and 5 rows in the email log, as before.
- ⚠️ Owner: TASKS.md, "Needs owner" 7 is new: the text of the email about a deleted account.
- Not checked: a claim with a real FCC license, on any stack.
- Reused: `CallsignField`, `Dialog`, `SensitiveActionDialog`. The layout of a 2FA method is now the shared `PanelItem`.

## 2026-12-29 16:02 — T8 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC1 to AC4). `./mvnw verify` green: 1235 backend tests (3 of them skipped), 208 frontend tests. No page and no endpoint changed, so the browser tests weren't run.
- What changed: a claim of the license that replaced the User's ham license moves the claim, contact details and credentials to the new Station, and the old one points to it (V26). Old callsigns find the new Station. The weekly update never activates a replaced Station again.
- One earlier verify run failed, because a new test used a callsign that isn't an amateur one. The test was corrected.
- Existing tests: only the made-up licenses changed, because a license now has an FRN.
- Left for T9: moving changed names and the district.
- Reused: `linkStation`, `StationTokenService.endAll`, `eraseUserDetails`, `TestStations.awaitAWaitingLock`.

## 2026-12-29 16:21 — T9 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC5 to AC8, and the rest of AC1: changed names and the district). `./mvnw verify` green: 1250 backend tests (3 of them skipped), 208 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 17 passed, each after a failed run (below). No page in this sprint.
- What changed: Users read and change names, district, email, phone and credentials of their own Stations through the API (V27). Releasing a Station and deleting the account erase these too.
- Failed browser tests, both before any change of a page, and not explained:
  - `AC10_dayNightToggleSwitchesColorsAndIsRemembered` didn't find the popup within 30 seconds, right after the stack was rebuilt. nginx answered every session request with 200. Afterwards it passed 10 times in a row, and in the whole set.
  - The sign-up test failed once in the empty stack with "SyntaxError: Unexpected token 'const'" inside Playwright, while filling in a field. The next run passed.
- Existing tests: the ones for releasing and replacing a Station now also check the names and the district.
- Development stack: rebuilt, volumes kept, V26 and V27 applied. No Stations and 5 rows in the email log, as before.
- Reused: `ValidPhoneNumber`, `PhoneNumbers`, `EmailAddresses`, `AccountSessions`, the version check pattern of `EmailTemplateService`.

## 2026-12-29 16:30 — T10 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC1, AC29). `./mvnw verify` green: 1250 backend tests (3 of them skipped), 217 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 17 passed.
- What changed: the admin portal has a top bar and a side menu, which opens as a dialog on a phone. The keys page moved to `/admin/config/keys` and shows the keys as rows. After logging in, an Admin comes to `/admin`.
- Looked at in screenshots, with made-up answers of the API: the keys page in Day and Night mode at computer and phone width, and the phone menu in both modes.
- Existing tests: three used the old address of the keys page (AC29). Their checks are the same.
- Left for T12: the link "Your account". Left for T14: the notifications popup. Both are shown as "coming later". On a phone the top bar needs four lines until then.
- Development stack: rebuilt, volumes kept. No Stations and 5 rows in the email log, as before.
- ⚠️ Owner: there is no design for the portal and no image of the logo, so the look is mine and the logo is the text "NCM Admin".
- Reused: `Dialog`, `Button`, `ButtonLink`, `Form`, `TextField`, `ThemeToggle`, `LogOutButton`, `ProtectedRoute`.

## 2026-12-29 16:55 — T11 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC2). `./mvnw verify` green: 1255 backend tests (3 of them skipped), 232 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 17 passed.
- What changed: the shared table `ListTable`, with sorting, search, filters and paging by the API, and editing in the row. Decision 0004. Its first user is the new Admin Users page, which finds Admins and edits their name and phone number.
- New dependency (approved): `@tanstack/react-table` 9.3.1, published 2026-10-12, with 4 small packages behind it. No install scripts, no advisories, signatures and origin confirmed by npm. The newest version was 4 days old, so not that one.
- Looked at in screenshots, with made-up answers of the API: the page with a row being edited, in Day and Night mode at computer and phone width.
- Existing tests: `GET /admin/admins` became a search with pages (AC2), so the tests that read the list use that. One test of guests at a protected address uses the keys instead.
- One earlier `e2e:setup` run failed, because my new step left the test on the wrong page.
- Left for T12: inviting, changing the address, removing. Left for T13: refreshing by itself.
- Development stack: rebuilt, volumes kept. No Stations and 5 rows in the email log, as before.
- Reused: `Form`, `TextField`, `useSchemaForm`, `useSensitiveAction`, `SortRules`, the search pattern of `UserController`.

## 2026-12-29 17:16 — T12 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC3, AC28, and the link "Your account" of AC1). `./mvnw verify` green: 1265 backend tests (3 of them skipped), 244 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 17 passed.
- What changed: owners (V28), protected in the service and by the database. Admins are invited, changed and removed on the Admin Users page. An Admin has an account page. The record of Admin actions takes any kind of ID. On a phone the top bar takes two lines, and its links are in the menu.
- Proved by breaking it on purpose, each restored afterwards:
  - Owner protection: without the check on changes, 3 tests of `AdminOwnerIntegrationTest` failed (200 instead of 403). Without the check on removals, 2 failed, and the database still refused the removal.
  - AC3: a made-up Admin endpoint without a record and without a recent code failed both rules of `AdminActionRecordTest`.
- The migration was tried by hand on six made-up databases, not by a test in the repository: first Admin recorded, no record with one active Admin, no record with two, first Admin removed, setup still open, and empty. On the development stack your Admin account is now the owner.
- Looked at in screenshots, with made-up answers of the API: both pages in Day and Night mode at computer and phone width. The invitation, the removal and the phone menu each in some of these combinations.
- Existing tests: the record's test that nothing can be changed sets another value now, because the ID is a text. The browser test for Admins uses the page instead of the API. Test Admins stop being owners before they are marked removed.
- Two earlier `e2e:setup` runs failed because of my new test steps: two status lines on the page, and a check that ran before the removal had finished.
- Development stack: rebuilt, volumes kept, V28 applied. No Stations and 5 rows in the email log, as before.
- ⚠️ Owner: README.md, "Owners", has the database command to add an owner.
- Reused: `ListTable`, `SensitiveActionDialog` (now shared), `useSensitiveAction`, the endpoints of A2.2. The form for a new address is now shared by both account pages.

## 2026-12-29 17:43 — T13 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC20, and AC21 and AC24 for the system log). `./mvnw verify` green: 1280 backend tests (3 of them skipped), 248 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 18 passed.
- What changed: NCM's log lines are also stored in the database for 90 days (V29), written in the background. The new page System Activities (`/admin/logs/system`) shows them and refreshes every 10 seconds.
- Proved by breaking it on purpose, each restored afterwards. In `SystemLogServiceIntegrationTest`:
  - With the text of libraries stored, both tests for AC21 failed: a database error brought an email address into the table.
  - With the messages of exceptions stored, one failed.
  - With only the logger's name checked, one failed: Spring's base classes log with the names of our classes.
- The log check of the empty stack now also looks for all its passwords, codes, addresses and callsigns in `system_log`.
- Looked at in screenshots, with made-up answers of the API: the page and an opened line, each in Day and Night mode at computer and phone width.
- Two earlier verify runs failed: my new test read an older line than it meant, and my own development server held a file that the build replaces.
- Existing tests: the menu has one link more (AC1). `AdminActionRecordTest` lists the new search.
- Left for T14, T15 and T17: the refresh on the other three log pages.
- Development stack: rebuilt, volumes kept, V29 applied. No Stations and 5 rows in the email log, as before.
- Reused: `ListTable`, `TableSearch`, `TableFilter`, `Dialog`, `SortRules`, `ExceptionSummary`, the pattern of the nightly jobs. The format of times is now the shared `DateTime`.

## 2026-12-29 17:57 — T14 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC22, AC23, and AC21 and AC24 for the errors). `./mvnw verify` green: 1297 backend tests (3 of them skipped), 254 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 18 passed.
- What changed: errors are stored (V30) and counted when they repeat. The new page Errors (`/admin/logs/error`) shows them, and an Admin can mark one as solved. The top bar has a bell with the number of open errors and the latest ten.
- New dependency (approved): `@radix-ui/react-popover` 1.4.1, published 2026-12-17, with its Radix parts and Floating UI, all from 2026-12-07 to 12-18. No advisories, signatures and origin confirmed by npm.
- Looked at in screenshots, with made-up answers of the API: the page, the bell's popup, an opened error and the question before solving, each in Day and Night mode at computer and phone width.
- Existing tests:
  - The menu and the top bar have the errors and the bell now (AC22, AC23).
  - `AdminActionRecordTest` lists the new search.
  - The test of the error handler passes one more argument to its constructor.
  - Tests of emails, imports and Station updates also check the recorded error.
  - The log check of the empty stack also looks in `system_error`. It leaves out callsigns there, because an error names its Station.
- Development stack: rebuilt, volumes kept, V30 applied. No Stations and 5 rows in the email log, as before.
- For T20: report an error with `SystemErrorRecorder.recordError(kind, subject, detail)`.
- Reused: `ListTable`, `TableSearch`, `TableFilter`, `SensitiveActionDialog`, `useAdminAction`, `LongText`, `WaitingRecords`, `LIVE_REFRESH`.

## 2026-12-29 18:08 — T15 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC24 for the Admin Actions). `./mvnw verify` green: 1303 backend tests (3 of them skipped), 256 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 18 passed.
- What changed: the new page Admin Actions (`/admin/logs/admin-actions`) shows every recorded action with the Admin's name, also for removed Admins. The changes to service keys come from the other database.
- Looked at in screenshots, with made-up answers of the API: the page in Day and Night mode at computer and phone width.
- One earlier `e2e:setup` run failed, because my new step matched two rows while the old list was still shown. Only that browser test changed after the verify run; it was linted and run again.
- Existing tests: the menu has one link more (AC1). `AdminActionRecordTest` lists the new search. The browser test for Admins got new steps.
- Development stack: rebuilt, volumes kept. No Stations and 5 rows in the email log, as before.
- Noticed, not changed: since T14 the script that every visitor of the public site loads is 26 kB larger (207 kB compressed, was 180). `AdminLayout` isn't loaded on demand like the pages, so the bell's popup is in it. Loading `AdminLayout` on demand in `routes.tsx` should solve it.
- Left for T17: the Emails page, the last of the four log pages.
- Reused: `ListTable`, `TableSearch`, `LIVE_REFRESH`, `SortRules`, the two existing records of actions.

## 2026-12-29 18:17 — Fix after T15 (sprint A2.5 + A2.6 + A2.7)
- Result: done. `./mvnw verify` green: 1303 backend tests (3 of them skipped), 256 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 18 passed. The verify run also covers the browser test that T15 changed last.
- What changed: the admin portal's layout is loaded on demand. The script that every visitor of the public site loads is 181 kB compressed again (was 207).
- Development stack: rebuilt, volumes kept.
- Reused: the way `routes.tsx` loads its pages.

## 2026-12-29 18:28 — T16 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC26, and the API part of AC25). `./mvnw verify` green: 1359 backend tests (3 of them skipped), 256 frontend tests. `npm run e2e` 11 passed, `npm run e2e:setup` 18 passed.
- What changed: endpoints to find, read, preview and save the email templates and the layout. Each template now has sample values and required values (V31). Saving needs a recent 2FA code and is recorded with the Admin. No template's text changed; a test previews and saves each one as it is.
- Found while testing: the Mustache library crashes on `{{}}` and shows an unclosed `{{name` as text. Both are refused now.
- Existing tests:
  - The template tests of A1.3 log in as an Admin now, because the methods are protected (AC25). The one that lists templates uses the search with pages (AC2).
  - The preview test takes its sample value from the test template instead of passing it.
  - `AdminActionRecordTest` lists the new search and the two previews.
- Development stack: rebuilt, volumes kept, V31 applied.
- Left for T17: the pages.
- Reused: `EmailTemplateRenderer`, `SortRules`, `AdminActionService`, the version check of A1.3.

## 2026-12-29 18:50 — T17 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC25, AC27, and AC24 for the emails, so AC24 is complete). `./mvnw verify` green: 1362 backend tests (3 of them skipped), 267 frontend tests. `npm run e2e` 14 passed, `npm run e2e:setup` 18 passed.
- What changed: the pages Email Templates (list, editor with preview, layout) and Emails (search, opened email). Emails are shown in a sandboxed frame with rules of its own in nginx.
- Proved in Chromium under NCM's real nginx headers, before building the pages: `frontend/e2e/emailFrame.spec.ts` shows an email that tries scripts, remote content, redirects, links and forms. Nothing runs, leaves the browser or moves the portal. Broken on purpose, by changing the frame page on its way to the browser:
  - Without the frame's strict rules, 10 requests went to the other server, and the test failed. Scripts still didn't run, because the inner sandbox stops them on its own.
  - With a loose inner sandbox, the test failed because the email was gone from the frame, with and without the strict rules.
- Not tested: the frame in Firefox and Safari. The tests run only in Chromium.
- Looked at in screenshots, with made-up answers of the API: the list, the editor, a mistake, the layout, the email log and an opened email, each in Day and Night mode at computer and phone width. The question before leaving only at computer width.
- Two earlier `e2e:setup` runs failed because of my new test steps: a check of the page behind an open dialog, and a click on an email's link, which the browser reports as refused. Only that browser test changed after the verify run; it was linted and run again.
- Existing tests:
  - Tests that read the email log do it as an Admin now, through `TestEmailLog`, because the log is protected (AC24).
  - The menu has two links more (AC1). `AdminActionRecordTest` lists the new search.
- Development stack: rebuilt, volumes kept.
- Reused: `ListTable`, `TableSearch`, `TableFilter`, `LIVE_REFRESH`, `Form`, `useAdminAction`, `useStayOnPage` (now also for changes that may not exist), `LongText`. The label, hint and error of `TextField` are now in `Field`, shared with the new `TextAreaField`.

## 2026-12-29 19:15 — T18 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC4 to AC8, and AC3 for these changes). `./mvnw verify` green: 1383 backend tests (3 of them skipped), 274 frontend tests. `npm run e2e` 14 passed, `npm run e2e:setup` 18 passed.
- What changed: the page Users (`/admin/users`) with search by email address or callsign, a status filter, and a dialog with everything an Admin can do: reset link, email change, removing the authenticator app, releasing a Station, suspending and restoring. Two new email templates and a field for details in the record of Admin actions (V32).
- Looked at in screenshots, with made-up answers of the API: the list, the dialog, and the dialogs for the email address, the app and a Station, each in Day and Night mode at computer and phone width.
- Two earlier `e2e:setup` runs failed: one because the browser test didn't compile, one because my new step matched two texts on the page.
- Existing tests:
  - The search for Users has the field `text` instead of `email`, because it finds callsigns too (AC4). The tests of A2.2 AC7 use it.
  - `AC26_aRecordHoldsOnlyIdsTheKindAndTheTime` lists the new field `detail` and has "FixedTexts" in its name. It still holds no personal data (AC8 needs to say which Station).
  - The browser test for suspending a User uses the page instead of the API (AC4).
  - The menu has one link more (AC1).
- Development stack: rebuilt, volumes kept, V32 applied. No Stations and 5 rows in the email log, as before.
- Reused: `ListTable`, `TableSearch`, `TableFilter`, `SensitiveActionDialog`, `useAdminAction`, `EmailAddressDialog` (was `AdminEmailDialog`), `ClaimRecordService`, `EmailLimitService`, `BackgroundEmailService`.

## 2026-12-29 19:38 — T19 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC9 to AC13). `./mvnw verify` green: 1414 backend tests (3 of them skipped), 283 frontend tests. `npm run e2e` 14 passed, `npm run e2e:setup` 18 passed.
- What changed: an Admin can act as a User for at most 30 minutes, from the Users page. A banner on every page names the User and has a button to stop. New email `impersonation-notice` (V33).
- Proved by breaking it on purpose, one at a time. Each time tests failed, and the code was restored:
  - A change without its record: the build test and `AC12_everyChangeIsRecordedWithTheAdmin`.
  - A longer time limit: `AC10_itEndsAfter30MinutesHoweverActiveTheAdminIs`.
  - The role of a User given to the impersonator: 12 tests, most of them for AC11.
  - The session not stored under the Admin's name: `AC13_endingTheAdminsSessionsEndsItWithoutALoginLeft`.
  - No check of the two accounts on each request: three tests for AC13.
  - The 8 hours counted for the User instead of the Admin: `AC10_theLimitsOfTheAdminsSessionKeepRunning`.
- Browser test: an Admin starts, changes the User's phone number and stops. The User gets the email, and the Admin Actions show all three.
- Looked at in screenshots, with made-up answers of the API: the banner on the home and account page, also scrolled, and the dialogs, each in Day and Night mode at computer and phone width. The scrolled page only in two of the four.
- One earlier `e2e:setup` run failed, because my new step matched two elements. Only one backend test changed after the browser tests, and the verify run covers it.
- Existing tests: `AdminActionRecordTest` checks the same as before. What it shares with the new build test is now in `EndpointCalls`.
- Not tested in a browser: the end by itself after 30 minutes. Tests of the API and of the banner cover it, with a changed clock.
- Development stack: rebuilt, volumes kept, V33 applied. No Stations and 5 rows in the email log, as before.
- Reused: `AccountSessions`, `AccessRules`, `BlockedAccountService`, `AdminActionService`, `UserHelpService`, `UserActionButton`, `useSensitiveAction`.

## 2026-12-29 20:17 — T20 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC14, AC15, AC16, AC18, and AC3 for these changes). `./mvnw verify` green: 1432 backend tests (3 of them skipped), 291 frontend tests. `npm run e2e` 14 passed, `npm run e2e:setup` 18 passed.
- What changed: the page Stations (`/admin/stations`) with licensed and temporary Stations, names edited in the row, and a dialog to type a location, reset it or enter a previous callsign. The page Callsign sign-ins (`/admin/stations/sign-ins`) searches and revokes. V34 stores whether a location was typed.
- The weekly update would have replaced a typed location without a what3words address, and would have looked up an address again every week that an Admin had already corrected. Both have a test now.
- Browser test: an Admin finds a signed-in Station, changes its name, types its location and ends its sign-in. The typed location is on the list of values that the log check looks for.
- Two earlier `e2e:setup` runs failed because my new step searched for a name that it then changed. The search finds the name on the license too now, which an Admin needs anyway.
- Looked at in screenshots, with made-up answers of the API: the list, a row being edited, and all dialogs and the sign-ins, each in Day and Night mode at computer and phone width. The title "Location" broke into two lines at 1280 pixels; T21 fixes it.
- Existing tests:
  - The browser test of the first Admin has 90 seconds instead of 30. It goes through most of the portal and took 28.5 seconds after T19. It checks everything it did before.
  - The menu has one link more (AC1). `AdminActionRecordTest` lists the new search.
- The refusal `PREVIOUS_STATION_CLAIMED` says "the previous callsign" instead of "your", because Admins see it too.
- Development stack: rebuilt, volumes kept, V34 applied. No Stations and 5 rows in the email log, as before.
- Reused: `ClaimRecordService.replaceStation` (its second half is shared now), `LicenseAddressService`, `LocationRouter`, `StationTokenManagementService`, `ListTable`, `useRowEditor`, `useSensitiveAction`. `UserActionButton` is now the shared `SensitiveActionButton`.

## 2026-12-29 20:37 — T21 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC17). `./mvnw verify` green: 1441 backend tests (3 of them skipped), 293 frontend tests. `npm run e2e` 17 passed, `npm run e2e:setup` 18 passed.
- What changed: a dialog on the Stations page with everything NCM knows about a location, and a map with a marker. The map's server is the setting `NCM_MAP_TILE_SERVER`.
- New dependencies, all approved: `leaflet` 1.9.4 (2023-05), `react-leaflet` 5.0.0 (2024-12-14), `@types/leaflet` 1.9.23 (2026-11-25). They bring `@react-leaflet/core` 3.0.0 and `@types/geojson`. `npm audit` found nothing, and `npm audit signatures` reported no problem.
- Proved in Chromium under NCM's real nginx headers (`frontend/e2e/stationMap.spec.ts`): the marker and the map's images appear, no rule is violated, nothing is loaded before the dialog opens, and the images are requested with only NCM's domain as the referrer. With the old Content-Security-Policy the same test failed, because the images were blocked. `/email-frame.html` is unchanged.
- Not tested: real images of OpenStreetMap, and Firefox and Safari. The tests answer the requests themselves.
- Looked at in screenshots, with made-up answers and images: the list, the dialog with a map and without a location, each in Day and Night mode at computer and phone width.
- Two problems on the way: Java crashed once while the image of the backend was built (exit code 134, as in "Needs owner" 5), and one `e2e:setup` run failed because I ran another browser test at the same time, which deleted its list of values. Both were repeated and passed.
- Development stack: rebuilt, volumes kept. No Stations and 5 rows in the email log, as before.
- ⚠️ Owner: `react-leaflet` has the license Hippocratic 2.1, which isn't a usual open-source license: it forbids uses that violate human rights. It is approved and nothing about NCM seems to conflict with it. If you don't want such a license, Leaflet alone (BSD) can do the same with a little more code.
- Reused: `Dialog`, `ProblemMessage`, `StationMapper`, `StationLocationService`.

## 2026-12-29 20:51 — T22 (sprint A2.5 + A2.6 + A2.7)
- Result: done (AC19). `./mvnw verify` green: 1448 backend tests (3 of them skipped), 303 frontend tests. `npm run e2e` 17 passed, `npm run e2e:setup` 18 passed.
- What changed: `/admin` is the dashboard. It shows the numbers of AC19 and the age of the FCC data, with "Import now". Accounts store when they were created (V35).
- Existing tests changed, because `/admin` no longer leads to the keys page (AC19): `AdminLayout.test.tsx`, `AdminLoginPage.test.tsx` and `adminSetup.spec.ts` (address after logging in, and Dashboard is no longer "coming later").
- The first run after `verify` failed: Java crashed while the backend image was built, and PostgreSQL crashed in the test stack, both with a segmentation fault. The browser tests and screenshots were repeated without a change to the code, and passed.
- Not tested: the time the page takes with 800,000 licenses (it never reads those tables), a refused import on the page (the refusal itself is tested in the backend), and a real import.
- Looked at in screenshots, with made-up answers: numbers with and without problems, and a started import, each in Day and Night mode at computer and phone width.
- Development stack: rebuilt, volumes kept, V35 applied. No Stations and 5 rows in the email log, as before.
- ⚠️ Owner: see "Needs owner" 5: PostgreSQL crashed on this computer too. Back up the development data.
- Reused: `AdminPage`, `Panel`, `DateTime`, `StatusMessage`, `ProblemMessage`, `LicenseRepository.findFileDate`, `ExternalServiceKeyService.listKeyStatuses`. The titles of the service keys are shared now (`serviceKeyTitles.ts`).

## 2026-12-29 21:15 — T23 (sprint A2.5 + A2.6 + A2.7)
- Result: done, with one open finding for the review (below). `./mvnw verify` green: 1455 backend tests (3 of them skipped), 305 frontend tests. `npm run e2e` 17 passed, `npm run e2e:setup` 19 passed.
- Criteria: a script found a named test for each one of A2.3 AC16, A2.4 AC17 and AC20, A2.5 AC1 to AC20, A2.6 AC1 to AC8 and A2.7 AC1 to AC29. I compared the test names with each criterion, and read the tests themselves only where a name left a doubt.
- Added:
  - A2.5 AC16: nginx limits sign-ins and claims, but not reading one's own Stations. No test covered nginx's part.
  - A2.6 AC1: two simultaneous claims of the same two Stations lock the older one first.
  - A2.6 AC1 and A2.7 AC28: `OlderDataMigrationIntegrationTest` runs V26 and V28 on older data in a second database. There was no way to test migrations before.
  - A2.7 AC4: the end of a suspension on the Users page. A2.7 AC19: a refused "Import now".
- Proved by breaking it on purpose, and restored: the other lock order, V26 without GMRS licenses, V28 with several Admins or without looking at the record. The new tests failed.
- "To prove" in TASKS.md: all eight are recorded, in T2 (7 days, unique callsign), T5 (address check, end of sign-ins), T12 (owners), T13 (system log), T17 (script in an email) and T19 (impersonation).
- Logs: I searched the output of the full test run, and `system_log`, `system_error` and the container logs of the browser tests' stack, for email addresses, phone numbers, codes, passwords, keys, addresses and locations. The only hit is an email address in the output of the test run.
- ⚠️ That hit is a real gap in the backend's own log, and small: TASKS.md, "Found by the final check". Not fixed, because an existing test would have to change.
- Looked at in screenshots, with made-up answers of the API, each in Day and Night mode at computer and phone width: the header of a signed-in station, the Stations panel, its address dialog with a refusal and its release dialog, the dialogs of Admin Users, "Confirm it's you", "Leave without saving?" and the scrolled impersonation banner. No layout faults.
- Documents: ROADMAP and the three specs say "Built", with the review open. Sentences in §6 of A2.5 and A2.7 that announced work of later tasks now say what was built. `.env.example` has every new setting; README and ARCHITECTURE needed no change.
- Development stack: rebuilt, volumes kept, all 35 migrations applied. No Stations and 5 rows in the email log, as before.
- ⚠️ Owner: "Needs owner" 5 is more serious now. Five `e2e:setup` runs failed before the sixth passed, without a change to the code: Java crashed while the image was built, Node crashed while the image was built, the running backend crashed in its garbage collector, and twice PostgreSQL found damaged pages in a new database.
- Not tested: Firefox, Safari, a real phone, a screen reader, real emails, real answers of the FCC, TomTom, what3words and OpenStreetMap, many Stations, production.
- Reused: `TestStations`, `DatabaseMigration.ncmFlyway`, `transactionTemplate` with a held lock as in the A2.6 AC4 test.

## 2026-12-30 20:15 — A2.7, map without react-leaflet
- Result: done. `./mvnw verify` green: 1455 backend tests (3 of them skipped), 308 frontend tests. `npm run e2e` 17 passed, `npm run e2e:setup` 19 passed.
- What changed: `react-leaflet` and `@react-leaflet/core` (both Hippocratic 2.1) are removed, approved by the owner on 2026-12-30. Leaflet alone draws the same map. Nothing was added or updated.
- The three components stay, because ARCHITECTURE §9.7 asks for one component per layer. Two small hooks replace the library: `useLeafletMap` creates and removes the map, `useMapLayer` one layer.
- One difference: if the location changes while the map is open, the map now moves there. Before, only the marker moved.
- New tests under React's StrictMode (`LocationMap.test.tsx`): one marker and one credit, a changed location, and removal. The second one failed with my first version, which made a new map for each location. No existing test changed.
- This computer: the owner removed a faulty memory stick on 2026-12-30, and 24 GB remain. The earlier "Needs owner" 5 is closed. A fresh `npm ci`, a clean `./mvnw clean verify` and a build of the images without the cache passed before the change. Nothing crashed in any run of this task. A full dump of the development database, thrown away at once, read all of its tables without an error, and PostgreSQL counts no damaged page. Indexes weren't checked.
- Looked at in screenshots, with made-up answers and images: the dialog with the map, in Day and Night mode at computer and phone width.
- Development stack: rebuilt, volumes kept.
- Not tested: real images of OpenStreetMap, Firefox, Safari.
- ⚠️ Owner: `npm audit` reports `minimatch`, a build tool ("Needs owner" 6).
- Reused: the marker, credit and settings of T21, and its browser test.

## 2026-12-30 20:24 — A2.7, red CI
- Result: done. `./mvnw verify` green on this computer: 1455 backend tests (3 of them skipped), 308 frontend tests. Not run on Linux or in CI yet.
- Cause: a race in `GeocodingLogIntegrationTest`, not a fault in NCM. Since T13 and T14, log lines and errors wait in memory until a job stores them. This test logs everything, so the database driver printed the waiting ones of earlier tests, also "Geocoding failed", into its log.
- What changed: the test has everything that waits stored before it raises the log level. No check was loosened: every assertion and the list of private values are as before.
- Proved, and restored: a waiting line and a waiting error each made the test fail every time without the fix. With both waiting, it passes with the fix. When NCM logged an address on purpose, all three tests failed.
- Other tests: only `EmailContentMaskingTest` also raises a log level, and only for the logger of web requests, so it can't have this problem.
- `ci.yml`: "Show container logs" runs only if `.env` exists. Otherwise its own error hid the real one.
- Reused: `SystemErrorRecorder.storeWaitingErrors`, `SystemLogWriter.storeWaitingLines`.

## 2026-12-30 21:30 — T25 (sprint A2.5 + A2.6 + A2.7)
- Result: done, except finding 6 (below). `./mvnw verify` green for each commit that changes code; the last one: 1472 backend tests (3 of them skipped), 308 frontend tests. `npm run e2e` 17 passed, `npm run e2e:setup` 19 passed.
- What changed: findings 1 to 5 of `REVIEW.md`, one commit each. The outcome is beside each finding. Findings and fixes were approved by the owner on 2026-12-30.
- Proved, and restored:
  - Finding 1: with the old code, saved details stayed on the Station after a release by the User, by an Admin and by deleting the account. With the reverse lock order, the test of the order failed.
  - Finding 2: without the driver's setting, all five new tests failed, and the address was in the log.
  - Finding 3: a change with `adminInSetup()` instead of a recent code passed the old test and fails the new one.
  - Finding 4: the new tests failed before the change.
- Existing test changed, approved by the owner: `AC21_theAddressInAnErrorOfTheDatabaseIsNotStored` now requires that the address isn't in the error or the log.
- Locks: the daily email about Stations without a location now also locks its Stations oldest first, so it can't block a deletion of an account that locks two.
- Not done: finding 6. The owner approved `npm audit fix`, but it would install `minimatch` 11.0.31, one day old, and every version without the fault is younger than 7 days. `package.json` and the lock file are unchanged.
- This computer: VS Code's Java extension builds into the same `target` folder. Once this left a broken generated file, and once `clean` failed. Nothing crashed. A clean build helped; I ran single tests in a copy of the repository.
- Development stack: rebuilt, volumes kept. No Stations and 5 rows in the email log, as before.
- ⚠️ Owner: "Needs owner" 6. Also, only read in the code and not tried: a claim locks the Station and then deletes its sign-ins, while the weekly update deletes the sign-ins of an ended Station and then changes the Station. If both hit the same Station at the same moment, PostgreSQL may end one of them. This is older than T25, and wasn't changed.
- Reused: `StationRepository.lockStation`, `TestStations.awaitWaitingLocks`, `EndpointCalls`.

## 2026-12-30 21:39 — T26 (sprint A2.5 + A2.6 + A2.7)
- Result: done. The report for the owner is a PDF outside the repository. Only documents changed in this commit, so `./mvnw verify` wasn't repeated for it.
- Linux: `./mvnw verify` passed on `50a1878` in a Linux container (UTC, clean clone): 1472 backend tests (3 of them skipped), the frontend's build, tests and lint, and the API client was up to date.
- ⚠️ Owner: CI on GitHub hasn't confirmed the fix yet. Push the branch, and merge only when CI is green. The possible lock problem between a claim and the weekly update is now the first follow-up in TASKS.md.

## 2026-12-31 20:50 — A2.7, red CI again
- Result: done. `./mvnw clean verify` green on this computer: 1472 backend tests (3 of them skipped), 308 frontend tests. The backend tests also passed in five random orders. Not run on Linux or in CI yet.
- Cause: tests that depended on which tests ran before them, not a fault in NCM. Maven runs the test classes in the order of the file system, so GitHub's order differs from this computer's.
- What changed, only in tests:
  - `SystemLogServiceIntegrationTest` has all waiting lines stored first. `SystemLogWriterTest` fills the queue of 2,000 lines on purpose, and then the lines of the next test were lost.
  - `EmailTemplateEditingIntegrationTest` looks only at the layout changes of its own Admin. `EmailTemplateServiceIntegrationTest` also changes the one layout. It still requires exactly one record.
  - `UserHelpIntegrationTest`, `UserManagementServiceIntegrationTest` and `ImpersonationIntegrationTest` delete their Stations. Leftover ones made `TemporaryStationServiceIntegrationTest` and `StationClaimServiceIntegrationTest` fail in two random orders. CI hadn't shown this yet.
- Proved: with GitHub's likely order, both test classes failed before the change and passed after it. In the log class, a different test failed than on GitHub, for the same reason. The random orders 11 and 22 failed before the last point and passed after it.
- Reused: `SystemLogWriter.storeWaitingLines`, `TestStations.deleteAll`.

## 2026-12-31 — sprint A2.5 + A2.6 + A2.7 closed
- Result: done. CI is green on `5a13101`, and the owner's tests in the browser look good. The owner approved setting A2.5, A2.6 and A2.7 to done.
- Not fully tested: claims. The owner's claim with a real license was refused, and the accepted form of the address is unclear to users. The FCC data is loaded in the development database. The likely cause, not confirmed: more than the street line was entered, or a word was written differently than on the license.
- Only documents changed, so `./mvnw verify` wasn't repeated.
- ⚠️ Owner: the address of a claim is now the first follow-up in TASKS.md. A2.3 and A2.4 stay "in progress", because their checks are open.

## 2026-12-31 21:45 — T0 (sprint A2B.1)
- Result: done. Only documents changed, so `./mvnw verify` wasn't run for this commit.
- What changed: branch, TASKS.md (open items carried over), acceptance criteria and owner decisions in spec A2B.1, ROADMAP with the owner's own new milestone M.A2B.
- The owner approved the plan on 2026-12-31, including `docs/UI.md`, decision 0005, and the changes to ARCHITECTURE §9.3 and §9.4.
- Reused: the lists of the last TASKS.md.

## 2026-12-31 22:01 — T1 (sprint A2B.1)
- Result: done (AC13 for the colors). Green: the backend's and the frontend's `verify`, run separately, 309 frontend tests, `npm run e2e` 17 passed, `npm run e2e:setup` 19 passed.
- What changed: the font Zalando Sans with its license (SIL OFL 1.1, read from the file's own data), the design's grays, tokens for the header, bands and the banner, and a shared `Icon` with shapes from Font Awesome Free. It replaces `BellIcon` and `OptionIcon`, so the sign-in popup now has the design's own icons.
- The contrast test has the new color pairs. Nothing was taken out of it.
- Looked at in screenshots: the sign-in popup on a computer in Day mode and on a phone in Night mode, and the login page in Day mode.
- For the next tasks: `./mvnw -pl frontend verify` needs the document that the backend tests write, and reinstalls `node_modules`. Don't run it beside the backend tests or another npm command.
- Reused: `tokens.test.ts`, the files in `design/`.

## 2026-12-31 22:25 — T2 (sprint A2B.1)
- Result: done (AC1 to AC4; the part of AC3 about the home page comes with T4). Green: the backend's `verify`, the frontend's build, lint and 325 tests, `npm run e2e` 18 passed, `npm run e2e:setup` 19 passed.
- What changed: the NCM header `SiteHeader` with its menu on a phone. The admin bar has the same look and the logo; what it does is unchanged. `ComingLater` is now a shared component.
- Existing tests changed:
  - "Your account" is "My Account" for Users: `routes.test.tsx`, `accountPage.spec.ts`, `accounts.spec.ts`, `stations.spec.ts`, and in `adminSetup.spec.ts` where the Admin acts as a User.
  - `fitsAPhone.ts` and the popup's phone test open the menu first. The width is now also checked with the menu closed.
  - Not in the plan: `adminSetup.spec.ts` and `accounts.spec.ts` count the 10 recovery codes inside the page's main part, because the header has a list now too. They still need exactly 10.
- Looked at in screenshots: the header as a guest, a Station with a 20-character callsign, a User and an Admin, from 320 to 1280 pixels wide, and the admin bar. The visitors were made up in the browser.
- Reused: `Button`, `Icon`, `HiddenText`, `ComingLater`, `ThemeToggle`, `LogOutButton`, `StationSignOut`, `SignInPopup`.

## 2026-12-31 22:34 — T3 (sprint A2B.1)
- Result: done (AC6). Green: the backend's `verify`, the frontend's build, lint and 347 tests, `npm run e2e` 20 passed, `npm run e2e:setup` 19 passed.
- What changed: the shared hook `useDialogAddress` for dialogs with an address, and `?signin` for the sign-in popup on every page with the NCM header.
- `useLinkToken` keeps the rest of the address when it removes the secret of an emailed link. Tests go through the whole history, also in a real browser, and find the secret nowhere.
- Proved, and restored: without keeping the query, without replacing the entry, without the guard against going back twice, without keeping `#`, and without removing `?signin` for others, the new tests failed each time.
- No existing test changed. All tests of spec A2.5 AC13 pass as they were.
- For T8: use one `useDialogAddress` per dialog, and show only the first if an address names two.
- Reused: `Dialog`, `useSession`, `SignInOptions`.

## 2026-12-31 22:49 — T3, correction (sprint A2B.1)
- Result: done. Only the test `useLinkToken.test.tsx` changed. The frontend's `verify` is green with it.
- Cause: the new tests of T3 sometimes failed on a busy computer. They looked at the history before NCM had finished.
- What it showed: someone who opens or closes the popup in the very moment in which NCM removes the secret of an emailed link can bring the secret back into the address for an instant. NCM then removes it again at once, and no history entry keeps it. A new test does exactly this. The browser already had this address, because the person opened the link.
- Proved, and restored: with a new history entry instead of a replaced one, all three history tests failed. After the change, 10 runs in a row passed, several at the same time.

## 2026-12-31 22:49 — T4 (sprint A2B.1)
- Result: done (AC3, AC5). Green: the backend's and the frontend's `verify`, run separately, 355 frontend tests, `npm run e2e` 21 passed, `npm run e2e:setup` 19 passed.
- What changed: `HomePage` with the banner, the four tiles, "Sign up" and the version. It replaces `SystemInfoPage` and `GuestPanel`. `useSystemInfo` is now a shared hook, because the Net Console needs it too.
- Existing tests changed:
  - The old page's tests moved to `HomePage.test.tsx`. The checks of the version, its error message and "Sign up" are the same. The checks of "Log in" became checks of the fourth tile, one per kind of visitor.
  - "offers no login to a logged-in User/Admin" looked for no link at all. The page has other links now, so it checks that nothing there offers to sign in, log in or sign up.
  - `routes.test.tsx` and `smoke.spec.ts` have the new title.
  - Tests that click "My Account" or "Admin portal" look for it in the header, because the home page has the same links. `smoke.spec.ts` looks for exactly "Sign in", because the tile says "Sign in to NCM".
- Looked at in screenshots: the home page in Day and Night mode at 1280 pixels, in Day mode at 700 and 320, and compared with the code of the design, which I did not open in a browser.
- Reused: `Icon`, `ComingLater`, `ButtonLink`, `ErrorMessage`, `useDialogAddress`.

## 2026-12-31 23:01 — T5 (sprint A2B.1)
- Result: done (AC10 and AC11 for the shared table; the Stations themselves come with T7). Green: the backend's `verify`, the frontend's build, lint and 361 tests, `npm run e2e` 21 passed, `npm run e2e:setup` 19 passed.
- What changed: `CompleteListTable` sorts a complete list in the browser and can show cards on a phone. It shares `SortableTable` with `ListTable`, whose tests are unchanged. Decision 0005, a pointer in 0004, and one sentence in ARCHITECTURE §9.3.
- The cards were not looked at yet, because no page has them before T7.
- Reused: `TableHeader`, `TableRow`, `TableCell`, `StatusMessage`, TanStack Table's own sorting.

## 2026-12-31 23:11 — T6 (sprint A2B.1)
- Result: done (AC7, AC8). Green: the backend's `verify`, the frontend's build, lint and 379 tests, `npm run e2e` 25 passed, `npm run e2e:setup` 19 passed.
- What changed: the Net Console at `/nets/sample` with title, notice, action bar, clock, disabled controls and five sections. Shared `SectionBox` and `Select`. `useSystemInfo` now also tells the difference between the server's clock and the computer's.
- At this commit, the buttons for the dialogs already change the address, but the dialogs come with T8. Stations and Timeline come with T7.
- Existing tests changed: `/nets/sample` joins the lists of pages in `smoke.spec.ts` and `routes.test.tsx`, as planned.
- Proved, and restored: with the computer's own time in the clock, two clock tests failed. Without hiding the sections, ten tests failed.
- Looked at in screenshots: the page at 1280 and 375 pixels in Day mode, and at 320 in Night mode.
- Reused: `Icon`, `ComingLater`, `TextField`, `Button`, `HiddenText`, `useSystemInfo`.

## 2026-12-31 23:21 — T7 (sprint A2B.1)
- Result: done (AC10, AC11). Green: the backend's `verify`, the frontend's build, lint and 390 tests, `npm run e2e` 27 passed, `npm run e2e:setup` 19 passed.
- What changed: Stations and Timeline with the rows of the design, sorted in the browser, and as cards on a phone. `DateTime` can show 24 hours.
- Checked from 320 to 1400 pixels in steps of 40: no table is wider than its box. At first nine columns were, at 1280 pixels, so tables with cards now have narrower columns.
- Proved, and restored: when missing values were not sorted last, the test for it failed.
- Looked at in screenshots: Stations at 1280, 950, 375 and 320 pixels, Timeline at 1280 and 375, in one of the two modes each.
- No existing test changed.
- Reused: `CompleteListTable`, `SectionBox`, `DateTime`, `Button`, `Icon`.

## 2026-12-31 23:33 — T8 (sprint A2B.1)
- Result: done (AC9, AC12). Green: the backend's and the frontend's `verify`, run separately, 413 frontend tests, `npm run e2e` 29 passed, `npm run e2e:setup` 19 passed.
- What changed: the five dialogs of the Net Console. `Dialog` can have a warning icon with a dark red frame. `useDialogAddress` opens only the first dialog that the address names.
- The first browser run failed in a new test, which typed before the dialog had the focus. The test now waits for it. After that, the tests of the Net Console passed six times in a row.
- Proved, and restored: with every named dialog open, and with CLOSE NET enabled by the right callsign, a test failed each time.
- Looked at in screenshots: each section and dialog, in Day or Night mode, at 1280 and at 375 or 320 pixels. I compared them with the files of the design, which I did not open in a browser.
- No existing check changed. `tokens.test.ts` has one more color pair.
- Not checked: a real screen reader, a real phone, Firefox and Safari.
- Reused: `Dialog`, `useDialogAddress`, `Select`, `TextField`, `StatusMessage`, `ButtonRow`.

## 2026-12-31 23:44 — T9 (sprint A2B.1)
- Result: done (AC14). Green: the backend's `verify`, the frontend's build, lint and 419 tests, `npm run e2e` 30 passed, `npm run e2e:setup` 19 passed.
- What changed: `docs/UI.md` with the rules of the spec's §3.4, the decisions of this sprint, a table of what to use for what, and a checklist for a new page. ARCHITECTURE §9.4 and the document map in CLAUDE.md point to it, one line each.
- The test for AC14 checks that every frontend file named in `docs/UI.md` exists, and that the parts of §3.4 are there. It failed for two wrong paths while I wrote it. Whether the rules say the right thing, only a reader can check.
- Also changed: on a phone, a very long last name on a Station's card starts a new line at the left. Before, its second line was indented. A name without any space or hyphen made the page wider than the phone, and doesn't any more. The new browser test fails with the old CSS.
- No existing test changed.
- Reused: `CompleteListTable`, `netConsole.spec.ts`.

## 2027-01-01 00:14 — T10 (sprint A2B.1)
- Result: done. AC1 to AC14 each have a named test. Green: `./mvnw verify` as one command on this computer, 1472 backend tests (3 of them skipped) and 433 frontend tests, `npm run e2e` 33 passed, `npm run e2e:setup` 19 passed.
- Linux: `./mvnw verify` passed in a Linux container (UTC, clean clone), with the same numbers, and the API client was up to date. The clone had the code of this commit. Earlier tries failed because of the container, not NCM: it had no `unzip` and no `libatomic1`, and the tests need `TESTCONTAINERS_HOST_OVERRIDE=host.docker.internal` there.
- What changed:
  - The page for an address that doesn't exist, or that can't be loaded, now has the NCM header. AC1 asks for it on every page, and this one had none.
  - Tests that were missing: every public page has the header (AC1); each Station with a name of normal length has at most three lines at 320 pixels (AC11); every section fits a phone in both modes, no public page makes the browser report an error, and three more color pairs (AC13).
  - An unused icon is gone. Specs A1, A2.2 and A2.5 have a short note where they still described the old header or home page.
  - Statuses: the spec is "Built, review open".
- Proved, and restored: without the change, the test for the unknown address failed. With a blocked picture on the pages, both tests for browser errors failed, and with the longest name included, the test for three lines failed.
- Existing tests changed: none of their checks. `collectBrowserErrors` is now shared by two browser tests, and the list of public pages in `routes.test.tsx` has a name.
- Looked at in screenshots, with made-up answers of the API: admin pages with a table at 1280, 375 and 320 pixels, compared with the version before this sprint, the admin bar at 320, Edit and Reports in Night mode, and the login, sign-up and account pages. Apart from the bar, font and colors, the admin tables look the same.
- Searched for leftovers: unused colors, icons, files, exports and CSS classes, real callsigns and names, and "Net Dashboard". Nothing else was found.
- Not checked: Firefox, Safari, a real phone, a real screen reader.
- ⚠️ Owner:
  1. Please look at the home page, `/nets/sample` and the admin portal in Night mode. No design exists for Night mode, so the colors are chosen by Claude.
  2. Please read `docs/UI.md`. Every later agent follows it.
  3. An address that doesn't exist says "This page could not be loaded. NCM may have been updated." That was so before, and it's misleading. Recommended: a text of its own, such as "This page doesn't exist", with a link to the home page.
  4. The new font is a little wider. In the admin table of Stations at 1280 pixels, the three buttons of a row now stand in three lines instead of two. Recommended: leave it, or make the side menu narrower later.
  5. `/nets/sample` is open to everyone who knows the address, also on a public server, until M.A4 replaces it. It holds only made-up data.
  6. CI on GitHub hasn't run for this branch yet. Push it, and merge only when CI is green and the review is done.
- Reused: `expectToFitAPhone`, `PUBLIC_PAGES`, `SiteHeader`.

## 2027-01-01 00:25 — T11 (sprint A2B.1)
- Result: done. Findings only, no code changed. `REVIEW.md` has 11 findings: 3 medium, 8 low, none serious.
- Checked: the whole diff, and the running stack after a rebuild. Lint, the Vitest tests and `npm run e2e` (33) are green. `./mvnw verify` and `npm run e2e:setup` were not run again.
- ⚠️ Owner (for review):
  1. ARCHITECTURE §9.2 says open dialogs are kept in component state, but the spec and `docs/UI.md` put them in the address. Recommended: one sentence in §9.2 that allows it (finding 3).
  2. The menu of the NCM header is built by hand, although ARCHITECTURE §9.5 asks for Radix. Recommended: accept it, because one markup serves computer and phone (finding 9).

## 2027-01-01 00:47 — T12 (sprint A2B.1)
- Result: done, and with it the sprint. Of the 11 findings in `REVIEW.md`, 9 are fixed, none was rejected, and 3 and 9 wait for the owner. Green: `./mvnw verify` as one command, 1472 backend tests (3 of them skipped) and 447 frontend tests, the frontend's `verify` alone, `npm run e2e` 39 passed, `npm run e2e:setup` 19 passed. The API client is up to date.
- What changed (each outcome is beside its finding):
  - `/licenses.txt` with the credit for the icons and the license of the font (1).
  - The secret of an emailed link is taken out of the address before the router exists, and is only in memory (6).
  - A dialog opens once, also after two fast clicks, and a dialog name that the page doesn't have no longer blocks it (5, 8).
  - The clock is right after a slow answer, and after the computer's clock is corrected (7).
  - Placeholder color, mouse pointer of disabled buttons, no loose dot for a missing value, and room for the Admin banner when scrolling (2, 4, 10, 11).
- Proved: for each of the 9 fixes, at least one new test failed on the old code. The tests of `linkToken.ts` itself are new with that file; for finding 6, the browser test failed first. For finding 11, the sample entry was added first, so that the test failed because of the dot.
- Existing tests: no check changed. `vitest.setup.ts` has a stand-in for `ResizeObserver`, which jsdom doesn't have. The sample Timeline has one more entry.
- Looked at in screenshots: the Timeline at 375 pixels in Day mode, and Close Net at 1280 in Night mode.
- Not checked: Firefox, Safari, a real phone, a real screen reader. `./mvnw verify` on Linux was not run again after these fixes; CI does that.
- ⚠️ Owner (for review):
  1. **Finding 3.** ARCHITECTURE §9.2 keeps open dialogs and the selected tab in component state, but the spec and `docs/UI.md` keep them in the address. Recommended: add to §9.2 "A dialog or section that opens without input from the visitor is in the address instead (`docs/UI.md` §5)." Otherwise a later agent may build the dialogs of M.A4 without addresses.
  2. **Finding 9.** The menu of the NCM header is built by hand, but ARCHITECTURE §9.5 asks for Radix. Recommended: accept it, with a line in the spec's §6, because one markup serves the row on a computer and the menu on a phone.
  3. **Licenses of the other libraries.** React, Leaflet, Radix and the others also ask for their license text to be passed on, and the build leaves it out. That was so before this sprint. Recommended: add their texts to `/licenses.txt` before NCM goes public.
  4. **Where the license file is named.** It is named only in the code of each page, because a visible text needs your decision. Recommended: a small "Licenses" link at the bottom of the home page.
  5. **Emailed link on a bad connection.** If its page can't be loaded, "Load again" then says "This link doesn't work", though the link still works when opened from the email again. Before, "Load again" kept the link, but the secret stayed in the browser's history. I chose the safer way. Recommended: keep it, and give that page a clearer text later.
  6. **A rare case that is left.** If someone opens a second emailed link in the same tab while the page "could not be loaded" is shown, its secret stays in that tab's history. Recommended: leave it, because it needs a loading error and two links, and the secret stays in that browser.
- Reused: `tokens.css`, `useSystemInfo`, `useDialogAddress`, `useLinkToken`, and the license text that was beside the font.

## 2027-01-01 01:00 — T0 (sprint A3.1)
- Result: done. Only documents changed, so `./mvnw verify` wasn't run for this commit.
- What changed: branch, TASKS.md, Current Focus and status in ROADMAP, status of the spec.
- Carried over: every item of "Needs owner", "Postponed fixes" and "Follow-ups". The open points "⚠️ Owner" of A2B.1 (T10 and T12) are now "Needs owner" 7 to 15. The one about CI is settled: it was green before the merge.
- Reused: the lists of the last TASKS.md.

## 2027-01-01 01:09 — T1 (sprint A3.1)
- Result: done (AC7). Green: the backend's `verify`, the frontend's build, lint and 449 tests, `npm run e2e` 39 passed, `npm run e2e:setup` 19 passed.
- What changed: the claim dialog says to type only the street line, without city, state and ZIP code, as on the license, with the example "123 N Main St" and "If the license says St, type St, not Street". The comparison is unchanged. A test checks that the text is the same for every callsign, so it reveals nothing.
- The follow-up about the claim's text is removed from TASKS.md. The comparison stays strict (owner's decision).
- No existing test changed.
- Looked at in screenshots, with a made-up User: the dialog at 1280 pixels in Day mode, and at 375 and 320 in Night mode.
- ⚠️ Owner (for review): please claim your own Station again with the new text. Only that shows whether the text was the problem.
- Reused: `Dialog`, `TextField`, the tests of `StationsPanel`.

## 2027-01-01 01:15 — T2 (sprint A3.1)
- Result: done (AC8). Green: the backend's `verify`, 1476 backend tests (3 of them skipped). The frontend didn't change since T1.
- The suspected fault was real: PostgreSQL ended one of the two with "deadlock detected". The new test `ClaimDuringUpdateIntegrationTest` holds the sign-in that both want to delete, so both transactions really overlap.
- What changed: `StationRecordService` locks a Station before it changes it or ends its sign-ins, like a claim. An earlier holder of a callsign is older, so it is locked before the new one: the rule "the oldest first, accounts after Stations" is kept.
- Also fixed, because AC8 asks for it: a changed license that was copied at the moment of a claim failed with a version conflict, if the claim moved the User's details to the same Station. The update now waits for the claim.
- Proved: on the old code, 3 of the 4 new tests failed, two with a deadlock and one with the version conflict. The fourth, where the claim comes first, passed before too.
- If the Station ends first, the claim is refused with "This Station has just ended. Please try again." (409), as before.
- No existing test changed. The follow-up is removed from TASKS.md.
- Reused: `TestStations.awaitWaitingLocks`, `StationRepository.lockStation`.

## 2027-01-01 01:20 — T3 (sprint A3.1)
- Result: done (AC1 for the default entries, AC2, AC4 for types and bands). Green: the backend's `verify`, 1494 backend tests (3 of them skipped). The frontend didn't change.
- What changed: migration V36 with Group Types, Net Types and Bands and their default entries, the three entities with one shared class, and their repositories.
- The database itself refuses a default entry with an owner, a custom one without, and the same name twice for one owner, ignoring capitals.
- No existing test changed.
- Reused: the way of `station_active_callsign_idx`, where only active rows must be unique.

## 2027-01-01 01:25 — T4 (sprint A3.1)
- Result: done (AC3 for a Group's frequencies, AC4 for Groups, AC5). Green: the backend's `verify`, 1512 backend tests (3 of them skipped). The frontend didn't change.
- What changed: migration V37 with Groups, logos, managers and frequencies, their entities and repositories, and `GroupAccessService` with the access check.
- Proved, and restored: without the access rule, and without the conditions for deleted Groups and blocked accounts, 7 tests failed. With the order turned around, the test for the order failed.
- Deleting a User account (A2.2) works unchanged: the account keeps its row, so no link breaks. The Group stays, and the manager has no rights while the account is deleted.
- Nothing calls the access check, the logo table or the repositories outside tests yet. A3.2 is the first to use them. `group_logo` has no entity yet, because no criterion of A3.1 needs it.
- No existing test changed. `TestUsers` can restore an account.
- ⚠️ Owner (for review):
  1. Limits that the spec doesn't name: Group name 100 characters, callsign 20, website 500, description 2,000, frequency 50, name of a type or band 50. Recommended: keep them; a later migration can raise them, but hardly lower them.
  2. A suspended manager doesn't count as an active one. So a Group whose only manager is suspended needs an Admin, like one whose manager deleted their account. I chose it because a suspended User can't do anything in NCM.
- Reused: `AccessRules.user`, `AccountSessions`, `NotFoundException`, `TestUsers`, `TestAdmins`, `TestLogin`.

## 2027-01-01 01:30 — T5 (sprint A3.1)
- Result: done (AC3 and AC4 for Preambles, Closings, Roll Calls and Net Templates). Green: the backend's `verify`, 1526 backend tests (3 of them skipped). The frontend didn't change.
- What changed: migration V38, the four entities with their shared classes, and their repositories.
- Proved, and restored: without the conditions for the Group and for deleted entries, with the order checked at once instead of at the end of a transaction, and without the Group in the link to a Roll Call, 11 of the 14 test runs failed.
- No existing test changed. Nothing calls these classes outside tests yet: A3.4 and A3.5 are the first.
- ⚠️ Owner (for review): more limits that the spec doesn't name: names of Preambles, Closings, Roll Calls and Net Templates 100 characters, default net name 200, callsign 20. The 20,000 characters of a text (A3.5) include its formatting.
- Reused: `BandFrequency` from T4, the link over two columns as in V20, `TestGroups`.

## 2027-01-01 01:38 — T6 (sprint A3.1)
- Result: done (AC6, and AC1 for the links of all tables). Green: the backend's `clean verify`, 1586 backend tests (3 of them skipped). The frontend didn't change.
- What changed: migration V39 with Group POIs and POI Types, and `GeoJsonValidator`. No entities or repositories for them: the owner moved everything else about POIs to M.A6.
- The first `verify` failed with "Unresolved compilation problem": VS Code had built into `backend/target` at the same time. A clean build passed without a change to the code.
- No existing test changed.
- For M.A6: call `GeoJsonValidator` before storing a POI. PostgreSQL also refuses the character `\u0000` in a JSON text, which the validator lets through, so that would be an unexpected error instead of a clear answer.
- ⚠️ Owner (for review): the limits for POIs (icon 64 KiB, GeoJSON 100,000 characters, name of a POI Type 50) are mine, until M.A6 is designed.
- Reused: the way of the other validators, Jackson, `TestGroups`.

## 2027-01-01 02:17 — T7 (sprint A3.1)
- Result: done. AC1 to AC8 each have a named test. Green: `./mvnw clean verify` as one command on this computer, 1586 backend tests (3 of them skipped) and 449 frontend tests, `npm run e2e` 39 passed, `npm run e2e:setup` 19 passed.
- Where the tests are:
  - AC1, AC2: `DefaultOrCustomEntryRepositoryIntegrationTest`. AC1 also: `GroupTablesIntegrationTest`, with every link of every table.
  - AC3, AC4: `GroupRepositoryIntegrationTest`, `GroupEntryRepositoryIntegrationTest`, and for types and bands the class of AC1.
  - AC5: `GroupAccessServiceIntegrationTest`, `GroupRepositoryIntegrationTest`. AC6: `GeoJsonValidatorTest`, `GroupTablesIntegrationTest`.
  - AC7: `StationsPanel.test.tsx` (`A31_AC7_…`). AC8: `ClaimDuringUpdateIntegrationTest`.
- Linux: `./mvnw verify` passed in a Linux container (UTC, clean clone) on `fc9602a`, with 1586 backend tests, and the API client was up to date. The two lines of test cleanup below came after it.
- Random orders: 62 passed at once, 31 and 93 failed. Both failures were older tests that depended on what ran before them, not faults in NCM. After the fix, 31 and 93 passed in the same order, and 124 too.
- Existing tests changed, only their cleanup and none of their checks:
  - `ImpersonationIntegrationTest` left its made-up map requests behind, which `GeocodingServiceIntegrationTest` then counted.
  - `StationClaimServiceIntegrationTest` now also deletes failed login attempts before each test, because other classes leave some.
- VS Code's Java extension broke three builds by writing into `backend/target` ("Unresolved compilation problem", or no tests run). `./mvnw clean …` helps each time.
- The development stack has the migrations V36 to V39. The FCC data was kept.
- Looked at in screenshots: the claim dialog at 1280, 375 and 320 pixels in Day and Night mode.
- Not checked: Firefox, Safari, a real phone, a claim with a real license.
- ⚠️ Owner (for review): the points of T1, T4, T5 and T6 above. Nothing blocks A3.2.
- Reused: the Linux recipe of sprint A2B.1, `TestGeocoding.reset`.

## 2027-01-01 02:28 — T8 (sprint A3.1)
- Result: done. Findings only, in `REVIEW.md`: 2 medium, 2 low. No code changed, so `./mvnw verify` wasn't run for this commit.
- The most important: `GeoJsonValidator` accepts a small text with huge numbers that makes PostgreSQL use 1 GB of memory (not reachable yet), and two of the new Station locks have no test that notices their removal. The locks themselves are right.
- No finding needs a new migration.
- Tried in a copy of the repository outside the project, which is deleted again: 9 rules broken on purpose, 7 noticed by the tests.
- Not checked: the full `verify`, browser tests, Linux and random orders.
- ⚠️ Owner: nothing new.
- Reused: the tests and helpers of this sprint.

## 2027-01-01 02:50 — T9 (sprint A3.1)
- Result: done, and with it the sprint. All 4 findings in `REVIEW.md` are fixed, none was rejected. Green: `./mvnw clean verify` as one command, 1621 backend tests (3 of them skipped) and 449 frontend tests, `npm run e2e` 39 passed, `npm run e2e:setup` 19 passed.
- What changed (each outcome is beside its finding):
  - `GeoJsonValidator` refuses what PostgreSQL can't store or would write out as a huge text (1). This replaces the note for M.A6 in T6: only the call of the validator is left to M.A6.
  - Tests for two Station locks (2, 3) and for an Admin who acts as a manager or as another User (4). The code they check was right and didn't change.
- Found by the new tests while building the fix: reading a number such as `-1e99999999999` threw an error that isn't a JSON error. The validator refuses it now.
- Proved, and restored: the old validator failed 31 of 91 test runs. Without each of the two locks, and with the access check asking for the Admin instead of the User, exactly the new tests failed.
- Existing tests: no check changed. One has a new name, because it now also refuses an invisible mark before the text. Some setup in `ClaimDuringUpdateIntegrationTest` is now shared.
- Not checked: Linux and random orders after these fixes. CI runs the tests on Linux.
- ⚠️ Owner (for review): a POI can't hold a number with more than 100 digits. This limit is mine, like the others for POIs, until M.A6 is designed.
- Reused: `runAtOnce`, `TestLogin.runWithCode`, `AccountSessions.startImpersonation`, Jackson.

## 2027-01-01 03:01 — T0 (sprint A3.2)
- Result: done. Setup only.
- What changed: branch `sprint/A3.2_2027-01-01` from `develop` (4ae2fd2), new `TASKS.md` from the sprint plan, Current Focus and the status of A3.2. "Needs owner", "Postponed fixes" and "Follow-ups" are carried over unchanged.
- No code changed, so `./mvnw verify` wasn't run for this commit.

## 2027-01-01 03:08 — T1 (sprint A3.2)
- Result: done (AC1). Green: `npm run build`, `npm run lint`, 455 frontend tests, `npm run e2e` 39 passed, `npm run e2e:setup` 19 passed. The backend didn't change.
- What changed: "My Account" stands beside "Log out", also in the phone menu, and "My Groups" among the pages. Both are there for logged-in Users only.
- "My Groups" still says "coming later" and can't be opened, because its page comes with T5 (`docs/UI.md` §1). T5 turns it into a `SiteLink` to `/groups` in `SiteMenu.tsx`.
- "My Account" now looks like a button, so the header no longer marks it while the account page is open. The link of Admins, "Admin portal", stays among the pages.
- Existing test changed: in `AC1_theHeaderFits` a User's pages no longer include "My Account", because the spec moves it.
- Looked at in screenshots: a User's header at 1280 and 320 pixels. Measured for all four kinds of visitors from 320 to 1280 pixels: one row from 1232 pixels on, and nothing sticks out.
- Reused: `ButtonLink`, `ComingLater`, `SiteLink`.

## 2027-01-01 03:18 — T2 (sprint A3.2)
- Result: done (AC2, AC3, AC5, AC6 and AC13 on the server). Green: the backend's `clean verify`, 1670 backend tests (3 of them skipped), 455 frontend tests, `npm run e2e` 39 passed, `npm run e2e:setup` 19 passed.
- What changed: `GET` and `POST /api/v1/groups`, `GET /api/v1/group-types` and `GET /api/v1/bands`.
- For the next agent:
  - `createGroup` gets `groupType` as a name, chosen or typed. `frequencies` is required, but may be empty. Each one has `bandId`, `frequency` and optionally `backupFrequency`. At most 50.
  - The answer is the Group with its frequencies, each with `bandId` and `bandName`.
  - Errors: `BAND_UNKNOWN` (422), and 400 with `fieldErrors`. Limits: name 100, type 50, callsign 20, website 500, description 2,000, frequency 50.
  - Group Types and Bands come as `id`, `name`, `isDefault`, the User's own ones first.
  - Reusable on the server: `DefaultOrCustomEntryRepository.findActiveByName`, `DefaultOrCustomEntryMapper`, and for requests `@RequiredLine`, `@PlainText` and `@ValidWebAddress`.
- Proved, and restored: without the rule for simultaneous saves of a Group Type, without the condition for deleted Groups, with every Band allowed, and with the name in the log, exactly the four tests for these failed.
- Existing tests changed: none of their checks. `TestGroups.deleteAll` also deletes typed Group Types.
- ⚠️ Owner (for review):
  1. A Group can have at most 50 frequencies. This limit is mine.
  2. Nothing limits how many Groups or Group Types one User creates, except that nginx slows down many requests from one address (T3). Recommended: leave it until someone misuses it, because an Admin can suspend that User.
- Reused: the split into `GroupService` and `GroupRecordService`, `AdminActionService.recordIfImpersonated`, `Texts`.

## 2027-01-01 03:38 — T3 (sprint A3.2)
- Result: done (AC7, AC8 on the server, and `hasLogo` for AC2). Green: the backend's `clean verify`, 1731 backend tests (3 of them skipped), 455 frontend tests, `npm run e2e` 40 passed, `npm run e2e:setup` 19 passed.
- What changed: `PUT` and `GET /api/v1/groups/{groupId}/logo`, `GroupLogoImages`, and two rules in nginx.
- How a file is checked: only a manager's file is read at all, and at most 5 MB of it. It must start like a PNG or JPG. Its size is read before anything is decoded: at most 25 megapixels, and at most 25,000 pixels on one side, because one very long row needs much memory too. Large pictures are decoded in steps, one file at a time. What is stored is always a picture that NCM drew itself.
- A JPG with more than 50 passes over the picture is refused, because thousands of them fit into a small file and would keep the server busy for minutes. Photos have about ten.
- Photos from a phone are turned upright. Phones store them on their side with a note, which the stored logo no longer has.
- nginx: 5 MB only for the address of a logo, 1 MB everywhere else as before. Creating Groups, uploading logos and inviting managers: 60 requests per minute and internet address, and 20 at once. Reading isn't limited.
- For the next agent:
  - The body of the upload is the file itself, as `application/octet-stream`. The generated client is `changeGroupLogo`. The answer is 204.
  - Errors (422): `LOGO_TOO_LARGE`, `LOGO_TOO_MANY_PIXELS`, `LOGO_UNREADABLE`, each with a text that can be shown. For a file of more than 5 MB nginx answers 413 with HTML and no `code`, so the dialog should check `file.size` first. nginx also answers 429 with HTML.
  - Show a logo with `<img src="/api/v1/groups/{id}/logo">`, only if `hasLogo` is true. A `blob:` address is blocked by the security rules of the site, so the dialog can't preview the chosen file without changing them.
  - Loading the same address again after a change shows the old picture until the page is drawn anew. This matters in A3.3.
- Checked in the image that runs on the server, with 256 MB of memory for Java: photos with 25 megapixels take about 0.1 to 1.2 seconds.
- Proved, and restored: with the access check after reading, without the rule for simultaneous uploads, without the lock on the Group, and with each of the four limits broken, 10 of the 61 test runs failed.
- No existing test changed.
- After a change to `docker/nginx/ncm.conf.template`, `EmailFrame.test.tsx` can fail on a developer's computer with "Denied ID". The cause is the cache of Vitest and not the code: delete `frontend/node_modules/.vitest-cache`. CI and `./mvnw verify` install everything anew and aren't affected.
- ⚠️ Owner (for review): the limits of 25,000 pixels on one side, of 50 passes in a JPG, and of 60 requests per minute are mine. They should never affect a real logo.
- Reused: `GroupAccessService.requireManager`, the limits of `/login` in nginx.

## 2027-01-01 03:59 — T4 (sprint A3.2)
- Result: done (AC9, AC10 and AC12, and AC11 on the server). Green: `./mvnw clean verify` as one command, 1764 backend tests (3 of them skipped) and 455 frontend tests, `npm run e2e` 40 passed, `npm run e2e:setup` 19 passed. The local stack is rebuilt and has V40.
- What changed: migration V40 with the invitations and two email templates, `GroupInvitationController`, `GroupInvitationService` (who may, limits, emails), `GroupManagerRecordService` (the stored managers and invitations) and a nightly cleanup at 03:35.
- For the next agent (T5 to T7):
  - `inviteGroupManager`: `POST /api/v1/groups/{groupId}/manager-invitations` with either `callsign` or `email`. Answer 204 for both. A callsign makes a manager at once, an address only gets an invitation. Call it once per entry, after the Group exists.
  - Errors: `CALLSIGN_NOT_CLAIMED` (422, the text suggests the email address), `ALREADY_MANAGER` (409), `TOO_MANY_INVITATIONS` (422), 400 with `fieldErrors`, 404 if the User doesn't manage the Group. nginx answers 429 with HTML and no `code`.
  - After an email address, the page must always say the same, such as "An invitation is on its way". It must not say that the address has an account, or that this User already manages the Group.
  - `getGroupInvitations`: `GET /api/v1/account/group-invitations` with `id`, `groupName`, `groupCallsign` and `expiresAt`. `acceptGroupInvitation`: `POST …/{id}/accept`. `declineGroupInvitation`: `DELETE …/{id}`. Both answer 204, or 404 if the invitation was used, has ended or belongs to someone else. After accepting, load the Groups again too.
  - Both emails link to `/groups`, which doesn't exist before T5. Someone who isn't logged in must come back to it after the login.
  - T2 and T3 above have the rest: creating, types, Bands and the logo.
- For A3.3 (managers of a Group):
  - `GroupRepository.lockActiveGroup` is the lock for every change of the managers. Use it for "the last manager can't be removed" too.
  - An open invitation stays valid if the manager who sent it is removed, or if the invited person was a manager and is removed. Recommended: removing a manager also deletes the open invitations to that person's address.
  - `GroupResponse` has no `version` and no `hasLogo` yet.
- Looked at: both emails as they arrived in the stand-in for SMTP2Go, rendered as a picture, and the whole way in the real stack with a throwaway browser test, which is deleted again: create a Group, upload a logo, add by callsign, invite, sign up with the invited address, accept. No address, callsign or Group name was in the logs.
- Proved, and restored: with six rules broken at once (the lock, the check of the manager, the invited address, end date and deleted Group in the list, accepting twice, giving back a refused count), 10 of 27 tests failed, among them the test of each rule. One of the 10 failed for another reason: it counted an email of the test before it. Each test now waits for its emails.
- Existing tests changed, because the spec adds to what they list: `EmailLimitServiceIntegrationTest` has the three new limits, and tries 25 times instead of 12, because one limit is 20. `GroupTablesIntegrationTest` also checks the two links of the new table. `TestGroups.deleteAll` also empties it.
- Not checked: real emails, Linux, random orders, Firefox, Safari.
- ⚠️ Owner (for review):
  1. The emails don't have the name of the Group. Users choose that name freely, and could otherwise have NCM send any text, such as a false warning, to any address. Recommended: keep it. The name is on My Groups after the login.
  2. Managers added by callsign count toward the 20 per User too, and one User gets at most 3 such emails per hour. These emails have their own count, because a shared one would show which address belongs to which callsign.
  3. Adding by callsign tells whether a User has claimed a callsign. The spec wants this. Only managers of a Group can ask, but everyone can create a Group. nginx allows 60 such requests per minute and internet address.
  4. A User whose callsign is added becomes a manager without being asked (spec §5.2). They can leave only once A3.3 is built.
- Reused: `EmailLimitService`, `BackgroundEmailService`, `AccountEmailService`, `EmailAddresses.normalize`, `Callsigns.normalize`, `GroupAccessService.requireManager`.

## 2027-01-01 04:19 — T5 (sprint A3.2)
- Result: done (AC2 without its button, AC11). Green: `npm run build`, `npm run lint`, 470 frontend tests, `npm run e2e` 40 passed, `npm run e2e:setup` 19 passed. The backend didn't change.
- What changed: the page `/groups` with a card per Group and the open invitations. "My Groups" in the header is now a link.
- "Create New Group +" comes with its dialog in T6. "Manage Group" says "coming later" until A3.3 builds that page; then `GroupCard.tsx` gets the link.
- Someone who opens a page that needs a login, such as `/groups` from an email, gets there after the login, also with 2FA. Before, everyone got to the home page. After a logout the next login still starts at the home page, so nobody gets to the last person's page. The page is remembered in the browser's history entry and not in the address.
- The loaded Groups are forgotten when the User's login ends, like the account.
- Accepting, or declining after a question, moves the focus to the message, because the button is gone then.
- Existing tests changed:
  - `AC1_theHeaderFits` and `A32_AC1_aUserHasMyGroups…`: "My Groups" is a link now (AC1, AC2).
  - `AC14_aNewPasswordEndsTheLoginsInOtherBrowsers` (e2e): the login that started at `/account` now ends at `/account` and not at the home page, because AC11 needs the way back after a login. What the test checks about the password is the same.
- Looked at: screenshots with and without Groups and invitations at 1280, 375 and 320 pixels, in Day and Night mode. Long names made the cards too narrow, so they are wider now.
- ⚠️ Owner (for review): the way back after a login works for all User pages and not only for My Groups. Recommended: keep it, because one rule is simpler and it is what people expect.
- Reused: `SectionBox`, `StatusMessage`, `ProblemMessage`, `Dialog`, `ComingLater`, `Icon`, `WithSession`. `Page` can now have buttons beside its title and use more width.

## 2027-01-01 04:28 — T6 (sprint A3.2)
- Result: done (AC3 to AC6 and AC8 in the browser, the button of AC2, and the dialog's part of AC7, AC9, AC10 and AC12). Green: `npm run build`, `npm run lint`, 507 frontend tests, `npm run e2e` 43 passed, `npm run e2e:setup` 20 passed. The backend didn't change.
- What changed: `CreateGroupDialog`, opened on My Groups by "Create New Group +" or `/groups?create-group`.
- If something fails:
  - The Group is created first, then its logo and managers are sent. What fails is shown with its reason in a second step of the dialog, where it can be corrected and tried again. That step has no form for the Group any more, so it can't be created twice.
  - If the connection breaks while the Group is created, NCM may have created it though the answer never came. Each try therefore first looks for a new Group with the same name and callsign, and uses it. Without this, trying again could make a second Group.
  - The dialog asks before typed information is lost: for its "×", Escape, the Back button and links. For closing the tab the browser asks. While the Group is being created, the dialog stays open.
- For the next agents:
  - `CreateGroupDialog` has `isOpen`, `onCreated(group)` and `onClose`. `onCreated` comes as soon as the Group exists, and the dialog may then still say what failed. So close it only in `onClose`. The caller gets `id`, `name` and `callsign`, which are also known if the answer got lost. Render it outside any form.
  - Pieces for A3.3 and A3.4: `FrequencyRows` and `FieldRows` (any rows of fields), `SuggestionField`, `SelectField`, `GroupCallsignField`, `LogoField`, `ManagerField`, `LeaveQuestion`, and the hooks `useAddGroupManager`, `useChangeGroupLogo`, `useBands`, `useCloseQuestion`. The rules are in `lib/groupRules.ts`.
  - `LeaveQuestion` is the part of `LeaveEditorDialog` that A3.4 wanted to move to `components/`. `useStayOnPage` now takes a function, so a page can leave right after it saved.
- Proved, and restored: with ten rules broken one after the other (also those of T5), the test of each failed. One of them, that Escape does nothing while the Group is created, first wasn't noticed; its test checks it now.
- Existing tests changed: none.
- Looked at: screenshots of the empty, wrong, filled and finished dialog, the question and the page afterwards, at 1280, 375 and 320 pixels in Day and Night mode. The second step was too wide and is narrower now.
- New browser tests: `e2e/groups.spec.ts` with made-up answers, and `e2e/empty-stack/groups.spec.ts` with the real NCM and the stand-in for emails: create a Group with a logo, add a claimed and an unclaimed callsign, invite an address, sign up with it, log in from `/groups`, accept. The check of the logs also looks for its Group name, callsigns and addresses.
- ⚠️ Owner (for review):
  1. If a logo fails, the file must be chosen again, because a browser doesn't let a page fill in a file.
  2. If the login ends while someone fills in the dialog, what they typed is lost. Recommended: leave it. Users are logged in for long, and keeping the text would mean storing it in the browser.
- Reused: `Dialog`, `Form`, `Field`, `TextField`, `TextAreaField`, `Select`, `useSchemaForm`, `useDialogAddress`, `useStayOnPage`, `problemText`.

## 2027-01-01 05:02 — T7 (sprint A3.2)
- Result: done. AC1 to AC13 each have a named test. Green: `./mvnw clean verify` as one command, 1764 backend tests (3 of them skipped) and 507 frontend tests, `npm run e2e` 43 passed, `npm run e2e:setup` 20 passed. The local stack is rebuilt.
- Where the tests are:
  - AC1: `SiteHeader.test.tsx`. AC2: `GroupServiceIntegrationTest`, `GroupLogoServiceIntegrationTest`, `GroupsPage.test.tsx`, `routes.test.tsx`, `queryClient.test.ts`, `groups.spec.ts`.
  - AC3: `GroupServiceIntegrationTest`, `CreateGroupDialog.test.tsx`, `groups.spec.ts`. AC4: `CreateGroupDialog.test.tsx`.
  - AC5, AC6: `GroupServiceIntegrationTest`, `CreateGroupDialog.test.tsx`; AC6 also `callsigns.test.ts`.
  - AC7: `GroupLogoImagesTest`, `GroupLogoServiceIntegrationTest`, `CreateGroupDialog.test.tsx`, `smoke.spec.ts`. AC8: `GroupLogoServiceIntegrationTest`, `CreateGroupDialog.test.tsx`.
  - AC9, AC10, AC12: `GroupInvitationServiceIntegrationTest`, `CreateGroupDialog.test.tsx`; AC9 and AC10 also `empty-stack/groups.spec.ts`.
  - AC11: `GroupInvitationServiceIntegrationTest`, `GroupInvitationTaskTest`, `GroupsPage.test.tsx`, `routes.test.tsx`, `empty-stack/groups.spec.ts`. AC13: `GroupServiceIntegrationTest`.
- The first full run failed in `routes.test.tsx`, at "/nets/sample shows the page…". The test waits one second, and after a fresh installation compiling this page for the first time took longer. The pages are now loaded once before these tests. Their checks and the second they wait are unchanged.
- Linux: `./mvnw verify` passed in a Linux container (UTC, clean clone) on `c164272` with that change, with the same numbers, and the API client was up to date. Random orders 31, 62 and 93 of the backend tests passed.
- Documents: `docs/UI.md` lists the new shared parts, the spec's §6 has the decisions of T5 and T6, and the statuses say "Built, review open".
- Looked at: My Groups with and without Groups, and the dialog empty, with errors, filled in, with its question and its second step, at 1280, 375 and 320 pixels in Day and Night mode. The only browser errors were the refused requests (422) that the test data asked for.
- Not checked: Firefox, Safari, a real phone with a real photo, real emails, a screen reader.
- ⚠️ Owner (for review): the points of T2 to T6 above. Nothing blocks A3.3.
- Reused: the Linux recipe of sprint A3.1.

## 2027-01-01 05:12 — T8 (sprint A3.2)
- Result: done. Review only, no code changed. `REVIEW.md` has 6 findings: 1 high, 1 medium, 4 low.
- The high one must be fixed before the merge: uploads of logos wait for each other without an end, so one User can block all of NCM with small files. Proved with the real Tomcat.
- The others: changes after a lost answer are dropped without a word; a refused manager counts toward the limits; 20 managers and a logo can go over nginx's limit; invisible characters pass as plain text; three rules of the dialog have no test.
- Checked: 21 rules broken on purpose in a copy of the repository, hostile pictures, spellings of addresses at nginx, the way back after the login. The copy is deleted.
- `./mvnw verify` wasn't run, because only documents changed.
- ⚠️ Owner: nothing new. The changed e2e test of T5 is justified by AC11.

## 2027-01-01 05:59 — T9 (sprint A3.2)
- Result: done, and with it the sprint. All 6 findings in `REVIEW.md` are fixed, none was rejected. Green: `./mvnw clean verify` as one command, 1794 backend tests (3 of them skipped) and 512 frontend tests, `npm run e2e` 43 passed, `npm run e2e:setup` 21 passed. The API client didn't change.
- What changed (each outcome, and the measurements of finding 1, are beside its finding):
  - Logos (1): at most 5 uploads are in NCM at once, and the others are told that NCM is busy. One file can take about 2.4 seconds at most. nginx has a limit of its own for logos. With 300 hostile uploads at once, NCM answered nobody before; now other requests take 1 second at most.
  - Dialog (1, 2, 6): a logo that failed stays chosen; after a lost answer it says that later changes aren't saved; three missing tests.
  - Managers (3, 4): a refused one no longer counts, and 20 at once fit into nginx's limit. Texts (5): invisible ones and those that turn their direction around are refused.
- Found while fixing: a video or second picture behind a phone's photo counted as passes, so such photos could be refused. NCM now counts the passes as Java's decoder finds them. Compared with the decoder on 1.2 million damaged files: never too few.
- Proved, and restored: 10 rules on the server, 5 in the dialog and the limit of nginx, each broken on purpose. Each was noticed by its test.
- Existing tests changed:
  - `AC7_aJpegThatTakesVeryLongToDecodeIsRefused` put its passes behind the end of the picture, where no decoder looks. It now has 51 real ones, and 50 are allowed.
  - `AC9_theSameCallsignTwiceAtOnceIsAddedOnce` also checks the count. Some setup in the tests of invitations and logos is now shared. No check was removed.
- Not checked: real phone photos, Firefox, Safari, a screen reader, Linux and random orders after these fixes. CI runs the tests on Linux.
- ⚠️ Owner (for review):
  1. The new limits are mine: 5 uploads with 3 seconds of waiting, 12 passes at 25 megapixels, and 10 logos per minute and address. Recommended: keep them.
  2. Someone with several internet addresses can still keep the logo queue full. Others then see "busy" for logos only. Recommended: leave it. nginx's gap with IPv6 (Postponed fix 1) applies here too.
  3. "Busy" is answered as a refused business rule (422), like a full limit of invitations, because ARCHITECTURE §5.2 has no code for it. 503 would fit better. Recommended: add 503 "busy, try again" to §5.2 and §5.6 when a second feature needs it.
  4. Login and other pages still say "NCM could not be reached" if nginx's limit stops them. Recommended: give them the same answer as Groups now have.
- Reused: `BusinessRuleException`, `EmailLimitService.send`, `ErrorMessage`, `readProblem`, `atOnce` of the invitation tests.

## 2027-01-01 06:40 — CI fix (sprint A3.2)
- Result: done. `npm run e2e:setup` no longer starts while Linux is still setting up Docker's network. Only test code changed, so `./mvnw verify` and `npm run e2e` weren't run.
- Cause: each new container gives the computer a network interface, and Linux checks its address for 1 to 2 seconds. When that ends, Chromium sees a changed network and aborts every open request (`ERR_NETWORK_CHANGED`). The tests started about one second after the last container.
- Evidence, with Chromium on Linux:
  - The abort comes in the same moment as the end of the check.
  - Aborting the login this way gives the failure of CI run 53135407154: no setup page within 5 seconds. The page says "NCM could not be reached. Try again in a moment.", and trying again works. Run 53103924391 names the error itself.
  - Starting half a second after a new container, 8 of 8 runs had aborted requests. With the new wait, 0 of 8.
  - A slow first login isn't the cause: with half a CPU, the setup page came after 1.3 seconds.
- What changed: `startEmptyStack` waits until Linux has checked all addresses, and fails after 15 seconds with the names of the interfaces. If a test fails, the log now lists the requests to NCM that failed, with method, path and result only. No check, time limit or workflow changed.
- Green: lint, `tsc -b`, `npm run e2e:setup` three times in a row, and once with one CPU for the backend, 21 passed each.
- Not checked: the whole `e2e:setup` on Linux. On Windows the wait does nothing, because Docker's network is in a virtual machine. CI will show it.
- ⚠️ Owner (for review): found on the way, older than this sprint, and not the cause. If a login works but NCM then can't be reached for about 7 seconds, the login form stays without any message. Logging in again helps. Recommended: show "NCM could not be reached" there, as a small task of its own, also for the step with the code.
- Reused: `startEmptyStack`, `compose`.

## 2027-01-01 06:55 — T0 (sprint A3.3)
- Result: done. Setup only.
- What changed: branch `sprint/A3.3_2027-01-01` from `develop` (46bee68), new `TASKS.md` from the sprint plan, Current Focus and the status of A3.3. "Needs owner", "Postponed fixes" and "Follow-ups" are carried over unchanged.
- No code changed, so `./mvnw verify` wasn't run for this commit.

## 2027-01-01 07:12 — T1 (sprint A3.3)
- Result: done (AC2, AC6 and AC8 on the server, for the information and the logo). Green: the backend's `clean verify`, 1815 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 512 frontend tests, `npm run e2e` 43 passed, `npm run e2e:setup` 21 passed. The local stack is rebuilt and has V41.
- What changed: `GET` and `PUT /api/v1/groups/{groupId}`, `DELETE …/logo`, versions for changes, migration V41 with a version for logos, and the limit of nginx for everything below a Group.
- For the next agents:
  - `getGroup` answers the Group with `version`, `logoVersion` (missing without a logo) and its frequencies.
  - `changeGroupInformation` takes `name`, `groupType` (a name, chosen or typed), `callsign`, `website`, `description` and `version`. An empty website or description is removed. It answers the changed Group.
  - `changeGroupLogo` and `removeGroupLogo` take `version` as a query parameter: the `logoVersion` that the page showed. Leave it out if the Group had no logo. Both answer 204, so load the Group and the list again.
  - Show a logo with `/api/v1/groups/{id}/logo?version={logoVersion}`, as `GroupLogo.tsx` does.
  - A conflict is 409 with the code `CONFLICT`.
  - On the server, every change of a Group by a User starts with `GroupAccessService.lockAsManager`, inside its transaction. `GroupVersions.requireUnchanged` compares versions.
- Proved, and restored: without the version check of the information or the logo, without the second check of the manager after the lock, without the access check of `getGroup`, with the old version in the answer, and with a copied Group Type, 10 of 30 tests failed, among them the test of each rule.
- `GroupEndpointAccessIntegrationTest` finds every endpoint below `/groups/{groupId}` itself and checks AC8 for it, also for later ones.
- Existing tests changed:
  - `AC7_severalFirstUploadsAtOnceAllSucceed` is now `AC7_A33_AC6_ofSeveralFirstUploadsAtOnceOneSucceeds`: AC6 says that none may overwrite another. The other logo tests send the version.
  - `AC2_theListSaysWhichGroupsHaveALogo`, `GroupsPage.test.tsx` and the made-up Groups of other tests: `hasLogo` became `logoVersion`. Otherwise My Groups would go on showing a replaced logo.
  - `GroupInvitationServiceIntegrationTest` uses `WaitingRequests`, which has its helper for requests at the same time. Its checks are the same.
- Reused: `requireManager`, `lockActiveGroup`, `ConflictException`, the checks of `CreateGroupRequest`.

## 2027-01-01 07:24 — T2 (sprint A3.3)
- Result: done (AC3 and its part of AC6 and AC8 on the server). Green: the backend's `clean verify`, 1830 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 512 frontend tests, `npm run e2e` 43 passed, `npm run e2e:setup` 21 passed. The local stack is rebuilt.
- What changed: `GroupFrequencyController` with four endpoints below `/api/v1/groups/{groupId}/frequencies`. `GroupFrequencyService` is now what Users do, and `GroupFrequencyRecordService` is its old part without the check of the caller.
- For the next agents:
  - `addGroupFrequency` (`POST`) takes `bandId`, `frequency` and optionally `backupFrequency`, and answers 201 with the saved one.
  - `changeGroupFrequency` (`PUT …/{frequencyId}`) takes the same and `version`, and answers the saved one with its new version.
  - `removeGroupFrequency` (`DELETE …/{frequencyId}?version=`) answers 204.
  - `reorderGroupFrequencies` (`PUT …/order`) takes `frequencies`: all of them in the new order, each with `id` and `version`. It answers the whole list. The moved ones have a new version, so use this answer for the next change. Send one request when the order is final, not one per step: nginx allows 60 changes per minute and address.
  - Errors: 409 `CONFLICT`, 422 `BAND_UNKNOWN` and `TOO_MANY_FREQUENCIES`, 400 with `fieldErrors`, and 404 both for the Group and for a frequency that someone else removed. Load the Group again after a 404: if that works, only the frequency is gone.
  - `getBands` has only the User's own and the default Bands. Add the Bands of the Group's frequencies (`bandId`, `bandName`) to the choice, or a row with the Band of another manager shows nothing.
- Proved, and restored: with nine rules broken on purpose, 10 of 16 tests failed, among them the tests of eight rules. That a custom Band of another Group is refused first wasn't noticed; its test checks it now.
- Existing tests changed: none. Two made-up bodies were added to `GroupEndpointAccessIntegrationTest`'s list.
- ⚠️ Owner (for review): if an answer gets lost while a frequency is added, trying again adds it twice. Recommended: leave it, because the manager sees both and can remove one.
- Reused: `lockAsManager`, `GroupVersions`, `WaitingRequests`, `BandFrequency`.

## 2027-01-01 07:41 — T3 (sprint A3.3)
- Result: done (AC4, AC5, AC7 and AC8 on the server). Green: `./mvnw clean verify` as one command, 1855 backend tests (3 of them skipped) and 512 frontend tests, `npm run e2e` 43 passed, `npm run e2e:setup` 21 passed. The local stack is rebuilt and has V42.
- What changed: `GroupManagerController`, `GroupManagerService`, `GroupDeletionService`, the email `group-deleted-notice`, its limit, and migration V42. `GroupInvitationService` now also checks after the lock that the inviting User still manages the Group.
- For the next agent (T4 to T7), together with the notes of T1 and T2:
  - `getGroupManagers`: `id`, `isYou`, and either `callsign`, `firstName` and `lastName` or `email`. The names can be missing, also with a callsign. The first manager comes first.
  - `removeGroupManager` (`DELETE …/managers/{managerId}`, 204) also works for leaving, with the own `id`. Errors: 422 `LAST_MANAGER`, and 404 if that manager or the own access is gone. After leaving, go to `/groups` and load the list again.
  - `getManagerInvitations`: `id`, `email`, `expiresAt`. `withdrawManagerInvitation` (`DELETE …/manager-invitations/{invitationId}`, 204, or 404 if it is gone). Adding is `inviteGroupManager` of A3.2.
  - After removing someone, the page should suggest a look at the open invitations: those that the removed manager sent to others still work.
  - `deleteGroup` (`DELETE /api/v1/groups/{groupId}`, 204). Errors: 403 `RECENT_PASSWORD_REQUIRED` or `RECENT_CODE_REQUIRED`, which `useRecentLogin` handles, 403 `IMPERSONATION_REFUSED`, and 404.
  - Every endpoint of the Group answers 404 `NOT_FOUND` to anyone who doesn't manage it. An `id` in the address that isn't a UUID is answered with 400 and not 404, so the page must show "not found" for that too.
  - Values that are empty come as `null`, also `logoVersion`, `website` and `backupFrequency`, though the generated types say that they are missing.
- For A3.4 and A3.5: start every change with `GroupAccessService.lockAsManager` inside its transaction, and every read with `requireManager`. `GroupEndpointAccessIntegrationTest` then needs only a right body for each new endpoint that takes one. nginx limits everything below `/api/v1/groups/` already.
- For A3.7: `GroupRecordService`, `GroupFrequencyRecordService` and `GroupManagerRecordService` don't check the caller and can be used by Admins. They expect a User where a custom Group Type, a Band or "added by" belongs to someone. `markDeleted` keeps everything but the invitations.
- Proved, and restored: with 19 rules broken on purpose in two rounds, 14 and 9 of 25 tests failed, among them the tests of each rule.
- Existing tests changed: `AC25_theLimitsAreTheApprovedOnes` has the new limit, because AC7 adds an email.
- Not checked: how the new email looks, real emails, Linux, random orders. T7 should do the last two.
- ⚠️ Owner (for review):
  1. The invitation of someone who was removed stops working, but stays in the list for up to 7 days. Recommended: keep it. Deleting it would show the managers that person's email address, which §5.3 hides from them.
  2. Someone who is removed from a Group isn't told by email, because the spec has an email only for a deletion. Recommended: leave it for now.
  3. Invitations that a removed manager sent to others still work, and the other managers can withdraw them. Recommended: keep it, because most of them are wanted.
  4. The email about a deletion doesn't say which Group it was. Recommended: keep it, as decided in A3.2. My Groups shows which ones are left.
  5. Suspended managers don't get that email, and the limit of 10 per hour is mine.
- Reused: `lockActiveGroup`, `userWithRecentLogin`, `BackgroundEmailService`, `EmailLimitService`, `WaitingRequests`.

## 2027-01-01 07:54 — T4 (sprint A3.3)
- Result: done (AC1, and AC8 in the browser). Green: `npm run build`, `npm run lint`, 533 frontend tests, `npm run e2e` 44 passed, `npm run e2e:setup` 21 passed. The backend didn't change.
- What changed: the page `/groups/{id}` with five sections, each with its own path. They say "coming later" until T5 and T6 and the later sprints fill them. "Manage Group" on My Groups is now a link.
- New page "This page doesn't exist", with a link home. It is shown for a Group that the User doesn't manage, an ID or section that doesn't exist, and every unknown address of NCM. This settles point 9 of "Needs owner" as recommended there, so it is removed from `TASKS.md`.
- Moved from the Net Console to `components/` and `hooks/`: `BarAction` (was `NetAction`), `BarActions`, `ComingLaterSection`, `SectionLinks`, `useScrollToSection`. How a section stands in the address stays in each feature, because one page uses `#` and the other paths.
- For A3.4 and A3.5: put the section into `GroupSections.tsx` in place of its "coming later", and load its data with a key that starts with `groupQueryKey(groupId)`. A page of its own, such as the template editor, gets its own route beside `/groups/:groupId/:section?`.
- Existing tests changed:
  - `A2B1_AC1_anAddressThatDoesNotExistHasTheNcmHeaderToo` expects the new page and not "could not be loaded".
  - `A32_AC2_eachGroupIsACardWithLogoNameAndCallsign` expects the link "Manage Group" and not "coming later", because this sprint builds the page.
- Reused: `Page`, `LoadingPage`, `ProblemMessage`, `ButtonLink`, `SectionBox`.
- Looked at: My Groups, the new page and a section at 1280, 375 and 320 pixels in Day and Night mode.

## 2027-01-01 08:13 — T5 (sprint A3.3)
- Result: done (AC2, AC3 and AC6 in the browser, and the question before leaving). Green: `npm run build`, `npm run lint`, 557 frontend tests, `npm run e2e` 47 passed, `npm run e2e:setup` 21 passed. The backend didn't change.
- What changed: the section "Group Information" with the information, the logo and the frequencies. Each part is saved on its own.
- If another manager saved first (AC6), nothing typed is lost:
  - Information: fields that this manager didn't touch take over what is saved now. For the others the page lists the saved value, and "Save again" replaces it. "Discard my changes" takes all saved values.
  - Frequency: its row says what is saved now. If someone removed it, saving adds it again. A chosen order stays and can be saved again.
- Frequencies: one row is edited at a time, and "Remove" asks in the row, because AC3 wants no dialog. The order changes with "Up" and "Down", also by keyboard, and is sent once.
- Changing the section keeps what was typed, so NCM doesn't ask then. It asks when someone leaves the page with something unsaved, by a link, Back or by closing the tab. `UnsavedWorkGuard` does this once for all sections.
- For A3.4 and A3.5: call `useUnsavedWork(isDirty)` in each form on the page of a Group. A dialog with `useCloseQuestion` replaces the page's question while it is open, because the router knows only one.
- New shared parts are in `docs/UI.md` §8, and two hints in §9.
- Found by the tests: `keepDirtyValues` of React Hook Form says that nothing is unsaved any more, so typed text would have been lost after a conflict. NCM merges the fields itself. And "Remove" first turned into "Yes, remove it" with the focus on it, so a second Enter would have removed the row.
- Proved, and restored: with nine rules broken one after the other, the tests of eight failed. The ninth, giving the focus back after a row moves, turned out not to be needed and is gone. A test in Chromium checks it.
- Existing tests changed: none.
- Looked at: the section with an open row, errors, the question, the new order, a conflict and the question before leaving, at 1280, 375 and 320 pixels in Day and Night mode.
- Reused: `Form`, `SuggestionField`, `SelectField`, `LogoField`, `LeaveQuestion`, `useStayOnPage`, `useFocusAfterEditing`, `useChangeGroupLogo`, the rules of `groupRules.ts`.

## 2027-01-01 08:22 — T6 (sprint A3.3)
- Result: done (AC4, AC5, AC7 and AC8 in the browser). Green: `npm run build`, `npm run lint`, 573 frontend tests, `npm run e2e` 48 passed, `npm run e2e:setup` 22 passed. The backend didn't change.
- What changed: the section "Group Managers" with the managers, adding one, and the open invitations. "Delete this Group" stands at the end of "Group Information".
- After removing someone, the page suggests looking at the open invitations, if there are any. Who leaves or deletes a Group gets to My Groups, which says so. That text is in the browser's history entry and not in the address.
- The only manager can't press "Leave this Group" and reads why. If the other managers are suspended, only NCM knows that and refuses it, and the page shows NCM's text.
- While an Admin acts as the User, "Delete this Group" can't be pressed and says why. NCM refuses it too (T3).
- Errors about a row stand above the list and not in a dialog, because the row may be gone by then.
- New browser test with the real NCM, in `e2e/empty-stack/groups.spec.ts`: a logo, frequencies, two managers, withdrawing, removing, leaving, a conflict, and deleting with the email. The only made-up answer is the one that asks for the password, because a real one needs 10 minutes of waiting. The check of the logs also looks for the new names, addresses and the website.
- Proved, and restored: with seven rules broken one after the other, the test of each failed.
- Existing tests changed: none. `GroupsPage.test.tsx` has one more.
- Looked at: the section, its questions, deleting, and an Admin who acts as the User, at 1280, 375 and 320 pixels in Day and Night mode, and the email about the deletion as it arrived in the stand-in, as a picture and as text.
- Reused: `SensitiveActionDialog`, `useSensitiveAction`, `ManagerField`, `useAddGroupManager`, `managerSchema`, `SectionBox`, `DateTime`.

## 2027-01-01 09:03 — T7 (sprint A3.3)
- Result: done. AC1 to AC8 each have a named test. Green: `./mvnw clean verify` as one command, 1855 backend tests (3 of them skipped) and 573 frontend tests, `npm run e2e` 48 passed, `npm run e2e:setup` 22 passed. The local stack is rebuilt.
- Where the tests are (names in the frontend start with `A33_`):
  - AC1: `GroupPage.test.tsx`, `GroupInformation.test.tsx` (unsaved changes), `GroupManagers.test.tsx`, `groups.spec.ts`.
  - AC2: `GroupInformationIntegrationTest`, `GroupLogoServiceIntegrationTest`, `GroupInformation.test.tsx`, `empty-stack/groups.spec.ts`.
  - AC3: `GroupFrequencyServiceIntegrationTest`, `GroupInformation.test.tsx`, both `groups.spec.ts`.
  - AC4, AC5: `GroupManagerServiceIntegrationTest`, `GroupManagers.test.tsx`, `empty-stack/groups.spec.ts`; AC4 also `groups.spec.ts`, AC5 also `GroupsPage.test.tsx`.
  - AC6: `GroupInformationIntegrationTest`, `GroupLogoServiceIntegrationTest`, `GroupFrequencyServiceIntegrationTest`, `GroupInformation.test.tsx`, `empty-stack/groups.spec.ts`.
  - AC7: `GroupDeletionServiceIntegrationTest`, `GroupManagers.test.tsx`, `GroupsPage.test.tsx`, `empty-stack/groups.spec.ts`.
  - AC8: `GroupEndpointAccessIntegrationTest` (every endpoint), `GroupInformationIntegrationTest`, `GroupFrequencyServiceIntegrationTest`, `GroupLogoServiceIntegrationTest`, `GroupPage.test.tsx`, `GroupManagers.test.tsx`, `empty-stack/groups.spec.ts`.
- Linux: `./mvnw verify` passed in a Linux container (UTC, clean clone) on `6c76603`, with the same numbers, and the API client was up to date. After it, only documents, the order of imports in three files and the two test classes below changed; the full run above covers those.
- Random orders of the backend tests: 62 and 93 passed. 31 failed in `WeeklyUpdateIntegrationTest` (AC20_AC22): it also found a system error about W1TST that an earlier test class had left. This weakness is older than this sprint. It passes now that the class starts clean.
- Existing tests changed: `WeeklyUpdateIntegrationTest` and `StationImportServiceIntegrationTest` now delete leftover system errors before each test, not only after it. No check in them changed.
- Documents: `docs/UI.md` §5, §8 and §9 (in T4 and T5), the spec's §6, and the statuses say "Built, review open".
- Looked at: all sections, questions and messages of the page, My Groups and "This page doesn't exist" at 1280, 375 and 320 pixels in Day and Night mode. The only browser errors were the refused request (409) that the made-up data asked for.
- Not checked: Firefox, Safari, a real phone, a screen reader, real emails.
- ⚠️ Owner (for review), besides the points of T2 and T3. Nothing blocks A3.4.
  1. Changing the section doesn't ask about unsaved changes, because nothing is lost: they are still there when one comes back. NCM asks only before someone leaves the page. Recommended: keep it.
  2. "Delete this Group" stands at the end of "Group Information", because the spec names no place. Recommended: keep it.
  3. Only one frequency can be edited at a time, and "Change the order" is a step of its own. Recommended: keep it, because nothing typed can then get lost. Moving rows by mouse could come with dnd-kit in A3.4.
  4. "This page doesn't exist" is also what someone sees who was removed from a Group while its page was open. What they had typed is gone then. Recommended: keep it, because AC8 wants no hint that the Group still exists.
  5. The name of a left or deleted Group stays in this browser's history entry for the message on My Groups. It is not in the address and never sent. Recommended: keep it.
- Reused: the Linux recipe of sprint A3.1.

## 2027-01-01 09:19 — T8 (sprint A3.3)
- Result: done. Findings only, no code changed. `REVIEW.md` has 3 findings: 2 medium, 1 low, all in the pages. All 8 criteria are implemented and tested.
- Findings: a logo of another manager can be replaced or removed without a word; what someone types while a form is being saved is lost; the message about a left or deleted Group comes back later, also for the next person in the same tab.
- Checked in a separate clone: 12 rules broken on the server, each noticed by a test; five requests at once without a deadlock; temporary tests of the pages. On the local stack: the limits and headers of nginx.
- Not run: `./mvnw verify` and the browser tests, because only documents changed.
- ⚠️ Owner: nothing to decide. Finding 3 disagrees with point 5 of T7 (the name of the Group in the history entry) and recommends showing the message only once.

## 2027-01-01 09:43 — T9 (sprint A3.3)
- Result: done, and with it the sprint. All 3 findings in `REVIEW.md` are fixed, none was rejected. Green: `./mvnw clean verify` as one command, 1855 backend tests (3 of them skipped) and 585 frontend tests, `npm run e2e` 49 passed, `npm run e2e:setup` 22 passed. The backend and the API client didn't change. The local stack is rebuilt.
- What changed (details are beside each finding):
  - Logo (1): replacing or removing it counts only for the logo that the manager saw when choosing the file or opening the question. Removing a frequency had the same mistake and is fixed too.
  - Forms (2): while a form is being saved, its fields are read-only and keep the focus. This is in the shared fields, so it covers every form of NCM, also the older ones.
  - My Groups (3): "… is deleted" and "You no longer manage …" are shown once and taken out of the browser's history.
- Found by playing finding 3 through with two Users in one tab: before the fix, the second User really read the name of the first User's Group. This is now a step of the browser test.
- For A3.4 and A3.5: three rules in `docs/UI.md` §9. A new kind of field, such as the text editor or a list to sort, must be read-only while `formState.isSubmitting`. A question or a chosen file keeps the version that it is about.
- Proved, and restored: 18 parts of the fixes were taken out one by one, and a test failed each time. The two-User step also failed without the fix.
- Existing tests changed, no check removed:
  - The long test in `empty-stack/groups.spec.ts` has one more step and 180 instead of 150 seconds, because two more logins wait for the login limit.
  - Setup code in `GroupInformation.test.tsx` and `GroupsPage.test.tsx` is now shared.
- Not checked: Firefox, Safari, a real phone, a screen reader, whether password managers still offer to save a password (the field is read-only for the moment of the login), Linux and random orders after these fixes. CI runs the tests on Linux.
- ⚠️ Owner (for review):
  1. Older than this sprint: who presses "Save" with the button itself loses the focus there, because the button is `disabled` while saving. Some older forms put it back into a field. Recommended: a small task that uses `isBusy` of `Button` in `Form`. I left it, because a test of A3.2 expects a disabled button.
  2. Read-only fields look the same as before while saving. Only the button turns paler. Recommended: keep it, because a change of color would flicker at each save.
  3. Point 5 of T7 (the name of the Group in the history entry) is settled by fix 3.
- Reused: `Field`, `isUnavailable` of `Button`, `groupQuery`, `isConflict`, `waitForLoginLimit`, `logIn`.

## 2027-01-01 09:59 — T0 (sprint A3.4)
- Result: done. Setup only.
- What changed: branch `sprint/A3.4_2027-01-01` from `develop` (6b2188f), new `TASKS.md` from the sprint plan, Current Focus and the status of A3.4. "Needs owner", "Postponed fixes" and "Follow-ups" are carried over unchanged.
- No code changed, so `./mvnw verify` wasn't run for this commit.

## 2027-01-01 10:17 — T1 (sprint A3.4)
- Result: done (AC7, AC8 and AC9 for Roll Calls on the server). Green: the backend's `clean verify`, 1893 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 585 frontend tests, `npm run e2e` 49 passed, `npm run e2e:setup` 22 passed. The local stack is rebuilt. No migration was needed.
- What changed: `RollCallController` with four endpoints below `/api/v1/groups/{groupId}/roll-calls`, `RollCallService` (who may) and `RollCallRecordService` (what is stored, for A3.7 too).
- For the next agents:
  - `getRollCalls`: all of them, by name, each with `id`, `name`, `callsigns` in their order, and `version`.
  - `createRollCall` (`POST`, 201) and `changeRollCall` (`PUT …/{rollCallId}?version=`) take `name` and `callsigns` and answer the saved Roll Call. `deleteRollCall` (`DELETE …/{rollCallId}?version=`) answers 204.
  - After deleting one, load the Net Templates again too: those that used it have none and a new version.
  - Errors: 400 with `fieldErrors` (`name`, `callsigns` if there are more than 200, `callsigns[3]` for a wrong one), 404 for the Group or a Roll Call that is gone, 409 `CONFLICT`, 422 `CALLSIGN_TWICE` and `TOO_MANY_ROLL_CALLS`.
- Choices: a callsign is 3 to 20 letters, digits and hyphens, because every Station of NCM has that form. So foreign and special event callsigns work, and `W1AW/4` doesn't. Deleting also compares the version, as in A3.3. A Group has at most 50 Roll Calls.
- A list that is far too long is cut before it is checked (`LongLists`). Otherwise one request of 1 MB could ask for an answer with hundreds of thousands of errors.
- Proved, and restored: with seven rules broken, the test of each failed (twice the same callsign, versions, Net Templates of a deleted one, the lock, another Group, the cut list, the access check).
- Existing tests changed: none of their checks. `GroupEndpointAccessIntegrationTest` has the bodies of the new endpoints.
- ⚠️ Owner (for review):
  1. The limit of 50 Roll Calls for one Group is mine.
  2. Callsigns with a slash, such as `W1AW/4`, are refused, because no Station in NCM can have one. Recommended: keep it until M.A4 decides how such a station checks in.
- Reused: `GroupAccessService.lockAsManager`, `GroupVersions`, `Callsigns.normalize`, `WaitingRequests`. `TemporaryCallsignValidator` now uses the new `StationCallsignValidator` for its first half.

## 2027-01-01 10:34 — T2 (sprint A3.4)
- Result: done (AC3, AC4, AC6, AC8 and AC9 for Net Templates on the server). Green: the backend's `clean verify`, 1931 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 585 frontend tests, `npm run e2e` 49 passed, `npm run e2e:setup` 22 passed. The local stack is rebuilt. No migration was needed.
- What changed: `NetTemplateController` with four endpoints below `/api/v1/groups/{groupId}/net-templates`, and `GET /api/v1/net-types`.
- For the next agent (T4, T5):
  - `getNetTemplates`: all of them, by name, each with `id`, `name`, `defaultNetName`, `netType` and `bands` (`id`, `name`), `frequencies` (`band`, `frequency`, `backupFrequency`), `rollCallId` and `version`. There is no endpoint for a single one: the editor takes it from this list. Empty values come as `null`.
  - `createNetTemplate` (`POST`, 201) and `changeNetTemplate` (`PUT …/{netTemplateId}?version=`) take `name`, `defaultNetName`, `netType`, `bands`, `frequencies` and optionally `rollCallId`, and answer the saved one. `deleteNetTemplate` (`DELETE …/{netTemplateId}?version=`) answers 204.
  - A Net Type or Band is sent either as `{id}` (chosen) or as `{name}` (typed), never both. Send the `id` whenever the text is one that the page knows, ignoring capitals. A typed name takes the User's own or the default entry with that name, or saves a new one for this User.
  - In `bands` and `frequencies`, the same new name may stand several times; it is saved once. A frequency's Band doesn't have to be in `bands`.
  - `getNetTypes` and `getBands` have only the User's own and the default ones. Offer also those of the Group's Net Templates and of its own frequencies, which the User may choose too. After saving, load both lists again, because typed ones are new there.
  - Errors: 400 with `fieldErrors` (such as `defaultNetName`), 404 for the Group or a Net Template that is gone, 409 `CONFLICT`, 422 `BAND_UNKNOWN`, `NET_TYPE_UNKNOWN`, `ROLL_CALL_UNKNOWN`, `TOO_MANY_NET_TEMPLATES` and `TOO_MANY_CUSTOM_ENTRIES`.
  - The five variables are `{group}`, `{groupcall}`, `{type}`, `{date}` and `{freq}`, in small letters. Every other brace is refused, also a single one.
- Deleting a Roll Call gives its Net Templates a new version. So an editor that was open before gets a 409 when it saves, and can't bring the Roll Call back.
- For A3.7: `RollCallRecordService` and `NetTemplateRecordService` have the lists without the check of a manager. A Band or Net Type that is removed stays in the Net Templates that use it and can't be chosen for others; a test covers it.
- Two requests that save the same new Bands at once could have waited for each other until the database ended one. They are saved in the same order now, and a test with two Groups and 50 Bands checks it.
- Proved, and restored: 14 rules were broken in two rounds, and the tests of each failed.
- Existing tests changed: none of their checks. `GroupServiceIntegrationTest` also asks for Net Types without a login, and `TestGroups` deletes typed Net Types and Bands.
- Seen once: `A33_AC2_theInformationCannotBeChangedWhileItIsSaved` failed while Docker was building at the same time, and passed in the runs after it. Right after saving, the page can show the old name for a moment until the loaded Group is drawn. This is older than this sprint, and nothing wrong is saved. If it happens again, the test should wait for the name.
- ⚠️ Owner (for review): limits that the spec doesn't name: 50 Net Templates for one Group, 50 Bands and 50 frequencies in each, and 200 Bands and 200 Net Types of one User's own.
- Reused: `BandRepository.findActiveForGroup`, now also with the Bands of Net Templates, `GroupVersions`, `LongLists`, `WaitingRequests`. What `GroupTypeService` did for a typed name is now `findOrAddByName`, shared by Group Types, Net Types and Bands.

## 2027-01-01 10:54 — T3 (sprint A3.4)
- Result: done (AC7, and AC9 for Roll Calls, in the dialog). Green: `./mvnw clean verify` as one command, 1931 backend tests (3 of them skipped) and 606 frontend tests, `npm run e2e` 49 passed, `npm run e2e:setup` 22 passed. The backend and the API client didn't change. The local stack is rebuilt.
- What changed: `RollCallDialog` in `features/groups`, for creating and editing a Roll Call. No page opens it before T4, so no end-to-end test uses it yet.
- **dnd-kit**, the only new package of this sprint: `@dnd-kit/core` 6.3.1 (December 5, 2024) and `@dnd-kit/sortable` 10.0.0 (December 4, 2024), both exact. They bring `@dnd-kit/utilities` 3.2.2 (2023) and `@dnd-kit/accessibility` 3.1.1 (2024). MIT, no install scripts. `npm audit` has nothing about them, only the two moderate problems of build tools that were known before. Their license text is in `/licenses.txt`.
- The Content-Security-Policy is unchanged. I built a temporary page with the dialog, served it with NCM's real nginx headers and used it in Chromium: nothing was blocked. dnd-kit sets styles only through `element.style`, which the policy allows.
- Tried there, with pictures in Day and Night at 1280, 375 and 320 pixels: dragging with the mouse and with touch events, the keyboard way, Escape while moving, the focus afterwards, saving, scrolling while dragging. Nothing stuck out at the side.
- With 200 callsigns: removing takes 79 ms, adding 14 ms, and dragging stays at 60 pictures a second. With a processor four times slower: 267 ms, 92 ms, and mostly 60 pictures a second with one pause of 333 ms.
- Found on the way, in shared code:
  - A form in a dialog also sent the form of the page around it. `Form` stops that now.
  - The router asks only one question at a time. With a dialog open, Back could have left a page with unsaved work without asking. `useCloseQuestion` now closes only the dialog then.
  - `/licenses.txt` has no character set in its header, so the "é" in a name could look broken. The file now starts with a mark (BOM) that tells browsers.
- For the next agent (T4, T5):
  - Props: `groupId`, `isOpen`, `rollCall` (leave it out to create one), `onSaved(rollCall)`, `onClose`. It can stand inside the form of the editor.
  - When `onSaved` is called, the new Roll Call is already in the loaded list, so the editor can choose it at once.
  - `useRollCalls` exists. `useNetTemplates` doesn't yet. After deleting a Roll Call, load the Net Templates again.
  - In the section, give creating an address such as `?new-roll-call` in `DIALOG_NAMES`. Editing has none, because an ID must not be in the address.
  - Put the editor page in an `UnsavedWorkGuard`, or Back loses its work while the dialog is open.
  - New rules are in `docs/UI.md` §8 and §9.
- Proved, and restored: 16 parts were taken out one by one. Tests noticed 15. The last one (Enter in "Add a callsign" must not also save) got a check, and the tests notice it now too.
- Existing tests changed, no check removed: the test of `/licenses.txt` in `smoke.spec.ts` has a new name and also looks for dnd-kit's text. The stand-in for `ResizeObserver` in `vitest.setup.ts` has `unobserve`, which dnd-kit calls.
- Not checked: a real screen reader, a real phone, Firefox, Safari, Linux, random test orders.
- ⚠️ Owner (for review):
  1. Pasting a whole list of callsigns isn't in the spec, so it's left out. Each callsign is added by itself. Recommended: a later task, because a list of 50 takes long to type.
  2. I chose version 6 of dnd-kit, whose last release is from 2024. Its successor `@dnd-kit/react` is still a 0.x version and needs more packages. Recommended: look again when it reaches 1.0.
  3. If someone presses the arrow keys very fast (every 30 ms) while moving a callsign, some presses are skipped. At four a second none were. The place that is read out is always the real one.
  4. If an error shows below "Add a callsign", the "Add" button moves down a little. Recommended: leave it.
- Reused: `Dialog`, `Form`, `TextField`, `LeaveQuestion`, `StatusMessage`, `useCloseQuestion`, `useGroupChange`, `explainConflict`, the text rule of the Group forms.

## 2027-01-01 11:12 — T4 (sprint A3.4)
- Result: done (AC1, and AC8 in the browser). Green: the backend's `verify`, 1931 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 617 frontend tests, `npm run e2e` 50 passed, `npm run e2e:setup` 22 passed. The backend and the API client didn't change. The local stack is rebuilt.
- What changed: the section "Net Templates" with a table of the Net Templates and one of the Roll Calls. "Create New Roll Call" opens the dialog at `?new-roll-call`. Name and pencil open the entry.
- "Create New Net Template" and the names of Net Templates lead to the editor, which comes in T5. Until then they show "This page doesn't exist".
- The question before deleting a Roll Call names the Net Templates that use it. If someone changed an entry after the question opened, NCM refuses to delete it and the page says so.
- Shared now: `CompleteListTable` can have buttons in its rows. `Button` and `ButtonLink` have a look for names that open something. `useAskedRemoval` has what "ask, remove, say what became of it" needs, and the open invitations of A3.3 use it too. `GoneGroupMessage` is now `ArrivalMessage`, because the editor needs the same.
- Existing tests changed: in `GroupManagers.test.tsx` and `GroupsPage.test.tsx` only the new name of the text in the history entry. `e2e/groups.spec.ts` has more made-up answers.
- Looked at: both tables, empty, with a question and after deleting, at 1280, 375 and 320 pixels in Day and Night mode.
- Reused: `SectionBox`, `GroupPart`, `CompleteListTable`, `ConfirmDialog`, `ActionOutcome`, `useGroupChange`, `explainConflict`, `RollCallDialog`, `useDialogAddress`.

## 2027-01-01 11:46 — T5 (sprint A3.4)
- Result: done (AC2 to AC6, and AC9 in the browser). Green: the backend's `verify`, 1931 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 655 frontend tests, `npm run e2e` 54 passed, `npm run e2e:setup` 23 passed. The backend and the API client didn't change. The local stack is rebuilt.
- What changed: the page `/groups/{id}/templates/new` and `/groups/{id}/templates/{templateId}`, one editor for both. After saving it goes back to the list.
- Typed rows (AC5): removing a Band takes its row away only if it has neither a frequency nor a backup. Empty rows aren't saved, and "Primary frequency" stands at the first row that has something in it.
- If another manager saved first, the editor works like the Group information of A3.3: that logic is now in `useVersionedForm` and `ConflictNotice`, and both use it. New for both: the page also names what the other manager changed and the page took over, such as a Roll Call that was deleted.
- If someone deletes the Net Template or the chosen Roll Call while the editor is open, nothing typed is lost, and the page says what happened.
- **The test that failed once** (`A33_AC2_theInformationCannotBeChangedWhileItIsSaved`): the page was wrong, not the test. After saving, the form reset itself to the Group that the page still had, and showed the old name for a moment until the new one was drawn. It now ignores a version that is older than the saved one. The test is unchanged. A new one, `A33_AC2_afterSavingTheOldInformationDoesNotComeBackForAMoment`, failed three times out of three without the fix.
- Found on the way, in shared code:
  - A list (`SelectField`) showed nothing if its value came before the text for it, as for a new Roll Call.
  - A list with a long entry was wider than a phone. This also affected the frequencies of a Group.
- `LeaveEditorDialog` of the email editor wasn't moved: its shared part is `LeaveQuestion` since A3.3, and the editor uses `UnsavedWorkGuard`.
- Browser test with the real NCM in `e2e/empty-stack/groups.spec.ts`: the order of a Roll Call by mouse and by keyboard, a Net Template with a new Band and a new Roll Call, a Roll Call that is deleted while the editor is open, and a deleted Net Template. The check of the logs also looks for the new names and callsigns.
- Proved, and restored: 20 parts were broken one by one. The tests of 19 failed. For the last one, a typed Band in other capitals, a check was added, and it fails now too.
- Existing tests changed: none of their checks. `routes.test.tsx` has one more address.
- Looked at: the editor empty, filled in, with errors, after a conflict, the question before leaving and the Roll Call dialog in it, at 1280, 375 and 320 pixels in Day and Night mode.
- Not checked: choosing a Band from the browser's own list of suggestions by hand. Tests only imitate what the browser sends then. Enter and "Add" work in any case.
- Reused: `FieldRows`, `FrequencyFields`, `SuggestionField`, `SelectField`, `UnsavedWorkGuard`, `RollCallDialog`, `useDialogAddress`, `useGroupChange`, `BandsProblem`, `SectionBox`, `ArrivalMessage`, the text rules of the Group forms.

## 2027-01-01 12:04 — T6, a fault found by the Linux run (sprint A3.4)
- Result: done. `./mvnw verify` in the Linux container on `6d55750` failed in one old frontend test: `AC6_noHistoryEntryHoldsTheSecretOfALinkWith ""` of `useLinkToken.test.tsx`.
- Cause: a fault in NCM, not in the test. Removing the secret of an emailed link from the address also removed the mark that NCM itself had opened the sign-in popup. If the popup was opened in that very moment, closing it left one history entry too many, so the person had to press Back twice. No secret stayed in the address.
- What changed: `useLinkToken` keeps the state of the history entry. The new test `AC6_closingADialogOpenedWhileTheSecretIsBeingRemovedLeavesNoExtraHistoryEntry` fails without this, with the same extra entry as in the Linux run.
- Changed existing test: `AC6_aDialogOpenedWhileTheSecretIsBeingRemovedDoesNotKeepIt` shares its page with the new test now. What it checks is the same.
- Reused: `useDialogAddress`, the helpers of the test.

## 2027-01-01 12:24 — T6 (sprint A3.4)
- Result: done. Green on `10ce331`, and after it only documents changed: `./mvnw clean verify` (1931 backend tests, 3 of them skipped, and 656 frontend tests), the same `verify` in a Linux container with a clean clone, `npm run e2e` 54 passed, `npm run e2e:setup` 23 passed. The API client is up to date. The local stack is rebuilt.
- The first Linux run, on `6d55750`, failed in one old test. The entry above has the cause and the fix. On `6d55750` the backend tests also passed in two random orders (17 and 48). The backend didn't change after that.
- Tests per criterion. The names have the number, such as `A34_AC1` in the frontend and `AC2` in the backend:
  - AC1: `NetTemplatesSection.test.tsx`, `e2e/groups.spec.ts`, `e2e/empty-stack/groups.spec.ts`
  - AC2: `NetTemplatePage.test.tsx`, `RollCallDialog.test.tsx`, `NetTemplateServiceIntegrationTest`, both `groups.spec.ts`
  - AC3: `NetTemplatePage.test.tsx`, `NetTemplateServiceIntegrationTest`, `DefaultNetNameValidatorTest`, `e2e/groups.spec.ts`
  - AC4, AC5, AC6: `NetTemplatePage.test.tsx`, `NetTemplateServiceIntegrationTest`, both `groups.spec.ts`
  - AC7: `RollCallDialog.test.tsx`, `RollCallServiceIntegrationTest`, `StationCallsignValidatorTest`, `e2e/empty-stack/groups.spec.ts`
  - AC8: `NetTemplatesSection.test.tsx`, `NetTemplatePage.test.tsx`, `NetTemplateServiceIntegrationTest`, `RollCallServiceIntegrationTest`, `e2e/empty-stack/groups.spec.ts`
  - AC9: `NetTemplatesSection.test.tsx`, `NetTemplatePage.test.tsx`, `RollCallDialog.test.tsx`, both integration tests, `e2e/empty-stack/groups.spec.ts`
  - Access to every endpoint: `GroupEndpointAccessIntegrationTest`
- Not checked: a real phone, a screen reader, Firefox, Safari, touch in the section and the editor.
- ⚠️ Owner (for review):
  - The order of the frequencies of a Net Template can't be changed, so a new primary frequency must be typed anew. The spec names no such change. Recommended: add "Up" and "Down" later, as the frequencies of a Group have since A3.3, if managers miss it.
  - Choosing a Band that already has a row adds no second row. Opening a saved Net Template adds no rows for its Bands without a frequency.
  - After a conflict, a new row with only a Band and nothing typed can disappear.
  - If an Admin removes a Band or Net Type (A3.7), the editor still offers it when the Group uses it elsewhere, and NCM then refuses it with a message. The API doesn't say that it was removed. To decide with A3.7.
  - After saving, the editor goes back to the list, which shows the message once. An existing Roll Call can be changed only in the section, not in the editor.
- For T7: a dialog with its own question inside a page with one makes React Router write "A router only supports one blocker at a time" to the console in tests. `useCloseQuestion` (T3) relies on the router asking only the newest one, which React Router doesn't promise. Tests cover it, but an upgrade of React Router could change it.

## 2027-01-01 12:43 — T7 (sprint A3.4)
- Result: done. Review only, no code changed. `REVIEW.md` has 5 findings: 3 medium, 2 low.
- Medium: Back loses a typed Roll Call without a question if its dialog was opened by its address; the dialog of a Roll Call stays open over another section after Back; the editor can break after Bands and rows are removed, if buttons are pressed without getting the focus.
- Low: whoever leaves while a Net Template is being saved is brought back to the list; the limit of 200 own Bands and Net Types can be exceeded with requests at once.
- For T8: fix findings 1 and 2 together, with one blocker for the page that asks an open dialog first.
- `./mvnw verify` wasn't run, because only documents changed.
- ⚠️ Owner: nothing new to decide. T6 saw the two questions of React Router as a risk for later upgrades; it is a fault today (finding 1).

## 2027-01-01 13:13 — T8 (sprint A3.4)
- Result: done, and with it the sprint. All 5 findings in `REVIEW.md` are fixed, none was rejected. Green: `./mvnw clean verify` as one command, 1932 backend tests (3 of them skipped) and 671 frontend tests, `npm run e2e` 56 passed, `npm run e2e:setup` 23 passed. The API client didn't change, and there is no migration. The local stack is rebuilt.
- What changed (details are beside each finding):
  - Questions about unsaved work (1, 2): `UnsavedWorkGuard` has the only blocker of a page and always asks an open dialog first. Back closes only the dialog if the dialog has no address. The console message about two blockers is gone.
  - Frequency rows (3): Bands and rows now use the same `useFieldArray`. The cause was `setValue`, which leaves the fields of removed rows in the form.
  - Leaving while a Net Template is saved (4): nobody is brought back.
  - Limit of 200 (5): requests of the same User that save new names take turns, always after the lock of the Group. The fixed order of saving from T2 isn't needed any more and is gone.
- For A3.5: a page with a dialog that has a form needs an `UnsavedWorkGuard` around both, and the dialog uses `useCloseQuestion` with `hasAddress`. The Group page has the guard already. Never add a second `useStayOnPage`. `FieldRows` gets its rows from outside. The rules are in `docs/UI.md` §5, §8 and §9.
- Proved, and restored: 12 parts of fixes 1 and 2 were broken one by one. The tests noticed 11, and the last one (Back while an unchanged dialog saves) got a test that fails without it. The tests of 3, 4 and 5 failed without their fixes too.
- Tried in Chromium with made-up answers, and not kept as tests: links, Back, Forward, a jump of two steps, Escape, "×" and reload on My Groups, the Group page, the editor, the sign-in popup and the email editor. Nothing typed was lost.
- Existing tests changed, no check removed:
  - `CreateGroupDialog.test.tsx` and `RollCallDialog.test.tsx`: the page around the dialog has the guard or says `hasAddress`, because both are required now.
  - `Form.test.tsx`: its rows come from outside `FieldRows`.
  - `NetTemplateServiceIntegrationTest`: two tests share helpers with the new one. One of them counts the Bands of its User instead of all that aren't default ones.
  - `NetTemplatePage.test.tsx`: the helper that reads the chosen Bands also works if there are none.
  - `vitest.setup.ts` and `e2e/browserErrors.ts` are stricter: they also fail on the router's warning about two blockers.
- Not checked: Firefox, Safari, a real phone, a screen reader, and Linux and random orders of the backend tests after these fixes. CI runs the tests on Linux.
- ⚠️ Owner (for review). Nothing blocks the merge.
  1. Questions without typed text, such as "Delete this Roll Call?" or "Remove the logo?", stay open if someone presses Back, while the section behind them changes. Nothing is lost, and the answer still does what the question says. Recommended: a small task that closes them with Back too. I left it, because it concerns older pages as well. Found by reading.
  2. Whoever leaves the page while a Group is being deleted is probably taken to My Groups when the answer comes, as in finding 4. Recommended: keep it, because the message there says that the Group is gone. Found by reading.
- Reused: `useStayOnPage`, `LeaveQuestion`, `WaitingRequests`, the pattern of the lock in `StationRepository.lockCallsign`.

## 2027-01-01 13:30 — T0 (sprint A3.5)
- Result: done. Setup only.
- What changed: branch `sprint/A3.5_2027-01-01` from `develop` (65935ec), new `TASKS.md` from the sprint plan, Current Focus and the status of A3.5. "Needs owner", "Postponed fixes" and "Follow-ups" are carried over unchanged.
- No code changed, so `./mvnw verify` wasn't run for this commit.

## 2027-01-01 14:06 — T1 (sprint A3.5)
- Result: done (AC4 and AC6 on the server). Green: the backend's `clean verify`, 2000 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 683 frontend tests, `npm run e2e` 56 passed, `npm run e2e:setup` 23 passed. The frontend checks ran together with those of T2. The local stack is rebuilt. No migration was needed: the tables are from A3.1.
- What changed: `PreambleController` and `ClosingController` with four endpoints each, below `/api/v1/groups/{groupId}/preambles` and `/closings`. `GroupTextService` (who may), `GroupTextRecordService` (what is stored, for A3.7 too) and `RichTexts` (the cleaning).
- **jsoup** 1.24.1 (November 3, 2026), exact. MIT. It brings no other package. Maven Central's checksum matches, and the OSV database has no advisory for it. It stays on the server, so `/licenses.txt` doesn't need it.
- For the next agents:
  - `getPreambles` and `getClosings`: all of them, by name, each with `id`, `name`, `text` (HTML), `dateAdded` and `version`.
  - `createPreamble` (`POST`, 201), `changePreamble` (`PUT …/{textId}?version=`) and `deletePreamble` (`DELETE …/{textId}?version=`, 204), and the same for Closings. They take `name` and `text`.
  - Errors: 400 with `fieldErrors`, 404 for the Group or an entry that is gone, 409 `CONFLICT`, 422 `TOO_MANY_TEXTS`, `TEXT_TOO_LONG` and `TEXT_EMPTY`.
- **What is stored:** only `p`, `br`, `strong`, `em`, `u`, `h3`, `h4`, `ul`, `ol` and `li`, without any attribute. Of scripts, styles and pictures nothing stays, of other elements only their text.
- **Hostile texts:** a text is refused before anything reads it if it has more than 20,000 characters, and again if it is longer after cleaning. The cleaning is repeated until the result doesn't change any more, because elements that may not stand inside each other are put right only when the text is read again. 200,000 made-up texts needed at most one repetition that still changed something. Hidden characters are removed also if they are written as a number, such as `&#1;`. More than 100 elements inside each other become flat.
- **Time:** I measured 31 kinds of hostile text of the full length. The slowest took about 12 ms on this computer with all repetitions, and most less than 5 ms. So cleaning is cheaper than a login, and nginx already limits the changes from one address.
- Proved, and restored: 15 parts were broken one by one, and the tests of each failed.
- Existing tests changed: none of their checks. `GroupEndpointAccessIntegrationTest` has the bodies of the new endpoints.
- ⚠️ Owner (for review):
  1. A Group can have 25 Preambles and 25 Closings. The spec names no limit. It is lower than the 50 of A3.4, because the list is loaded with all texts.
  2. A text without anything to read in it is refused.
- Reused: `GroupAccessService.lockAsManager`, `GroupVersions`, `GroupEntryRepository`, `PlainTextValidator`, `WaitingRequests`.

## 2027-01-01 14:06 — T2 (sprint A3.5)
- Result: done (AC3, AC5). Green together with T1, see there. No page uses the editor before T3.
- What changed: `RichTextField` (the editor in a form) and `RichText` (shows a stored text, read-only). Both are in `docs/UI.md` §8.
- **Tiptap** 3.35.3 (December 18, 2026), exact and the same for all 13 packages: `core`, `pm`, `react`, `extensions` (undo) and one extension for each kind of formatting. The starter kit isn't used, because it brings links, code and quotes. MIT, no install scripts, and neither `npm audit` nor OSV knows a problem of a new package. 3.35.4 was one day old.
- It brings 20 more packages: two optional Tiptap menus that NCM doesn't use and that aren't in the built pages, `fast-equals`, a types package, and ProseMirror with its helpers. The newest versions of three ProseMirror packages were only 5 days old, so the lock file has the ones before: `view` 1.45.0, `transform` 1.13.1 and `changeset` 2.5.0, all of December 22.
- Their license texts are in `/licenses.txt`.
- **Size:** the editor is a file of its own, 368 kB, or 113 kB as it is sent (compressed). The browser loads it only when a dialog with an editor opens or a text is shown.
- **Security rules (AC5):** the Content-Security-Policy is unchanged. Tiptap adds no style element (`injectCSS: false`); its styles are in `.module.css` files. A text is never put into the page as HTML. Even if something harmful were stored, `RichText` would show only the allowed formatting.
- The look of headings and lists needs class names in the editor. They are taken out before a text is sent, and they don't count as characters.
- Existing tests changed, no check removed: the test of `/licenses.txt` in `smoke.spec.ts` has a new name and also looks for Tiptap. `vitest.setup.ts` has stand-ins for two sizes that jsdom doesn't know. `Field` gives its label an ID.
- Reused: `Field`, `StatusMessage`, `PanelError`, `Icon`, `HiddenText`.

## 2027-01-01 14:24 — T3 (sprint A3.5)
- Result: done (AC1, AC2, and AC3 to AC6 in the browser). Green: `npm run build`, `npm run lint`, 703 frontend tests, `npm run e2e` 59 passed, `npm run e2e:setup` 24 passed. The backend and the API client didn't change. The local stack is rebuilt.
- What changed: the section "Preambles & Closings" has a table for each, with names, the day they were added, and "Edit" and "Delete". "Create New Preamble" and "Create New Closing" open a dialog at `?new-preamble` and `?new-closing`. The dialog for an existing one has no address.
- After a conflict, what was typed stays and the dialog shows the saved text above the message, read-only. Saving again replaces it.
- Shared with the Roll Calls now: `EntryList`, `EntryFormDialog` and `useEntrySave` (`docs/UI.md` §8). They replace `DeleteRollCallDialog` and `useRollCallEditor`. The tests of the Roll Calls pass unchanged.
- Faults of T2 found in the browser, and fixed:
  - Pasting from Word made the browser report blocked styles (AC5). Nothing was let through, but the reports would hide real ones. Pasted styles are now renamed before they are read.
  - Text from Google Docs became bold as a whole. Bold, italic and underlined words of Google Docs now stay as they are.
  - The cells of a pasted table stuck together. Each is a line now.
  - Numbered lists had uneven spacing, and the focus ring of a long text was cut off at the bottom.
- Browser test with the real NCM in `e2e/empty-stack/groups.spec.ts`: create, format, change, conflict and delete, and a request with `<script>` sent directly to the API.
- Proved, and restored: parts of the page, the dialogs and the editor were broken one by one, and a test failed each time. Three gaps came up that way, and their tests are added: the plain cells of a table, and the address of a dialog in another section. The third was code without effect, which is removed.
- Measured: with a text of 19,860 characters, 20 keys take less than 100 ms, and pasting 1 MB takes about 260 ms. The deepest nesting that NCM stores opens without sticking out at 320 pixels.
- Looked at: the section, the editor, errors, a conflict and the question before closing, at 1280, 375 and 320 pixels in Day and Night mode.
- Existing tests changed, no check removed: `e2e/groups.spec.ts` has more made-up answers. The A3.4 test in `e2e/empty-stack/groups.spec.ts` creates its Group with a helper that the new test uses too.
- Not checked: a real phone, a screen reader, Firefox, Safari.
- Reused: `SectionBox`, `CompleteListTable`, `useAskedRemoval`, `useCloseQuestion`, `useGroupChange`, `explainConflict`, `useDialogAddress`, `RichTextField`, `RichText`, `madeUpText`.

## 2027-01-01 14:53 — T4 (sprint A3.5)
- Result: done. Green on `61cd103`, and after it only documents changed: `./mvnw clean verify` (2000 backend tests, 3 of them skipped, and 703 frontend tests), `./mvnw verify` in a Linux container with a clean clone (the same numbers), the backend tests in two random orders (17 and 48), `npm run e2e` 59 passed, `npm run e2e:setup` 24 passed. The API client is up to date. The local stack is rebuilt.
- The editor's file is 369 kB now, or 114 kB as it is sent. The main file of all pages is 657 kB (198 kB). It was 653 kB after A3.4, and the build already warned about its size then.
- What changed: documents only. The spec's §6 has what was decided while building, and the statuses say "Built, review open". T5 and T6 stay open.
- Tests per criterion. The names have the number, such as `A35_AC1` in the frontend and `AC4` in the backend:
  - AC1: `GroupTextsSection.test.tsx`, both `groups.spec.ts`
  - AC2: `GroupTextsSection.test.tsx`, `RichTextField.test.tsx`, `GroupTextServiceIntegrationTest`, both `groups.spec.ts`
  - AC3: `RichTextField.test.tsx`, both `groups.spec.ts`
  - AC4: `RichTextsTest`, `GroupTextServiceIntegrationTest`, `RichTextField.test.tsx`, `e2e/empty-stack/groups.spec.ts`
  - AC5: `RichText.test.tsx`, `RichTextField.test.tsx`, both `groups.spec.ts`
  - AC6: `GroupTextServiceIntegrationTest`, `GroupTextsSection.test.tsx`, `e2e/empty-stack/groups.spec.ts`. What an Admin does as the User: `A27_AC12_whatAnAdminDoesAsTheUserIsRecorded`
  - Access to every endpoint: `GroupEndpointAccessIntegrationTest`
- Not checked: Firefox, Safari, a real phone, a screen reader.
- ⚠️ Owner (for review):
  1. The 20,000 characters include the formatting, so a text with much formatting has a little less room. Recommended: keep it. That is still many pages to read aloud.
  2. There is no button for a list inside a list, because Tab leads out of the editor. Such lists come only from pasted texts. Recommended: keep it until managers ask for it.
  3. Variables such as `{group}` don't work in Preambles and Closings, because the spec names none. Recommended: decide it when nets show these texts.
  4. The tables show only the name and the day, not the beginning of the text. Recommended: keep it, because names tell them apart.
  5. Tiptap brings two small menu packages that NCM doesn't use. They aren't in the built pages. Recommended: accept them.
  6. The limit of 25 for each kind and the refusal of empty texts are in the T1 entry. Recommended: keep both.
- For A3.7: `GroupTextRecordService.findTexts(kind, groupId)` doesn't check who asks, so the Admin's service must do that first. `RichText` shows a text read-only. `EntryList` and `EntryFormDialog` can be used for an Admin's tables too, if the Admin may change entries.

## 2027-01-01 15:17 — T5 (sprint A3.5)
- Result: done. Review by a fresh agent, findings only. No code, test or spec changed.
- What changed: `REVIEW.md` has 6 findings, 1 medium and 5 low:
  1. Medium: pasting a screenshot makes the browser report a blocked picture (AC5). Nothing of it stays.
  2. Low: some broken, deeply nested texts sent directly to the API give an error 500, because jsoup fails on them. Nothing is stored.
  3. Low: a pasted text made on purpose can freeze the tab.
  4. Low: two rare forms of pasted HTML still cause reports.
  5. Low: a click on the label "Text" doesn't give the editor the focus.
  6. Low: `AC1_theTopBarHasEverythingAnAdminNeedsOnEveryPage` waits only 1 second for the code of the portal. I found no fault in the page, and the cause is likely, not proved.
- Correction to T1: the slowest text takes about 15 ms when NCM is warm and 75 ms the first time, not 12 ms. That is still harmless.
- For T6: what was tried and found right, and what wasn't checked, is at the end of `REVIEW.md`. The suggested fixes weren't tried in the editor.
- `./mvnw verify` wasn't run for this commit, because it changes documents only.
- ⚠️ Owner: nothing new.

## 2027-01-01 15:56 — T6 (sprint A3.5)
- Result: done, and with it the sprint. All 6 findings in `REVIEW.md` were confirmed and are fixed, none was rejected. Green on `431a8f7`, and after it only documents changed: `./mvnw clean verify` as one command, 2005 backend tests (3 of them skipped) and 709 frontend tests, `npm run e2e` 62 passed, `npm run e2e:setup` 24 passed. The API client didn't change, and there is no migration. The local stack is rebuilt once and keeps its data.
- What changed (details are beside each finding):
  - Pasting (1, 3, 4): `DOMParser` reads pasted HTML before the editor does, instead of patterns on its text. Without a text on the clipboard, such as for a screenshot, nothing is pasted. At most 200,000 characters can be pasted or dropped at once. The Content-Security-Policy is unchanged, and the browser reports nothing.
  - Broken texts sent directly to the API (2): 422 `TEXT_NOT_READABLE` instead of an error 500.
  - A click on the label "Text" gives the editor the focus (5).
  - Tests that wait for late code (6): seven test files load it before they start, also `AdminLayout.test.tsx`.
- Proved, and restored: each fix was taken out, and its tests failed. For 6, all late code was made 1.5 seconds slower: 11 tests in 7 files failed before the fix, and none after it.
- Tried in Chromium under NCM's security rules, and not kept as tests: HTML with 23 outside addresses (no request, no report), and 16 kinds of long texts to find the limit.
- The first `verify` failed, because a path that I had added to `docs/UI.md` was wrong. An existing test found it.
- Existing tests changed, no check removed:
  - `AdminLayout`, `LogOutButton`, `useLinkToken`, `RichText`, `RichTextField`, `GroupTextsSection` and `StationsPage` load the late code first. `routes.test.tsx` shares its `loadPages` with them (`testing/loadPages.ts`).
  - `RichTextsTest`: the random test shares its parts with a new one. Its made-up texts are the same.
- Not checked: Firefox, Safari, a real phone, a screen reader, real copies from Word or Google Docs (only HTML like theirs), and Linux and random orders of the backend tests after these fixes. CI runs the tests on Linux.
- ⚠️ Owner (for review). Nothing blocks the merge.
  1. The limit of 200,000 characters for pasting counts what the other program adds, such as styles, or pictures that are written into the HTML. So a normal text with such a picture can be refused. The message then suggests pasting a smaller part or pasting without formatting. Recommended: keep the limit, and try it once with a long Word document. A higher limit lets a text made on purpose stop the page for longer.
  2. Within the limit, such a text can still stop the page for about 5 seconds, because the browser itself is slow with it. Nothing typed is lost. Recommended: accept it.
- Reused: `BusinessRuleException`, `StatusMessage`, `loadPages` from `routes.test.tsx`, `collectBrowserErrors`, `paste`.

## 2027-01-01 16:14 — T0 (sprint A3.7)
- Result: done. Setup only.
- What changed: branch `sprint/A3.7_2027-01-01` from `develop` (15bbb89), new `TASKS.md` from the sprint plan, Current Focus and the status of A3.7. "Needs owner", "Postponed fixes" and "Follow-ups" are carried over unchanged.
- No code changed, so `./mvnw verify` wasn't run for this commit.

## 2027-01-01 16:26 — T1 (sprint A3.7)
- Result: done (AC1, and AC3 on the server). Green: the backend's `clean verify`, 2019 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 709 frontend tests. `npm run e2e` and `npm run e2e:setup` run after T3, because no page uses these endpoints yet.
- What changed: 11 endpoints that only read, all below `/api/v1/admin/groups`. `GroupManagementService` (search and one Group), `GroupContentService` (what an Admin sees but can't change) and `ManagerManagementService`. No migration.
- For the next agent (T4, T5):
  - `searchGroups` (`POST /search?page=&size=&sort=`) takes `text` (may be empty) and optionally `groupType` (a whole name), `isDeleted` and `isWithoutActiveManager`. Each row has `id`, `name`, `callsign`, `groupType`, `dateAdded`, `activeManagerCount` and `isDeleted`. It can be sorted by all of them but `id` and `isDeleted`; any other field is 422 `SORT_UNKNOWN`. Without `isDeleted`, deleted Groups are in the list too.
  - `text` finds part of the name or callsign of the Group, or of a manager's callsign, name or email address. Suspended managers are found, deleted accounts aren't, which is also what the list of managers shows.
  - `getUsedGroupTypes` (`GET /used-group-types`): the names for the type filter, as a list of texts. Also typed and removed types, each name once, at most the 100 most used.
  - `getGroupAsAdmin` (`GET /{groupId}`) answers the same `GroupResponse` as for a manager, also for a deleted Group. New in `GroupResponse`: `isDeleted`, always false for managers.
  - Read-only, with the same answers as for a manager: `getGroupLogoAsAdmin` (`/logo`), `getPreamblesAsAdmin`, `getClosingsAsAdmin`, `getNetTemplatesAsAdmin`, `getRollCallsAsAdmin`, `getManagerInvitationsAsAdmin`.
  - `getGroupManagersAsAdmin` (`/managers`) is different: `id`, `callsign`, `firstName`, `lastName`, always `email`, and `isSuspended` instead of `isYou`.
  - A Group that doesn't exist is 404 at all of them.
- **Speed:** with 5,000 Groups, 15,000 managers and 5,000 Stations, the whole query takes about 14 ms in the database. A first version that looked up each row took 230 ms and more. No new index is needed: a search for part of a text reads the tables anyway. A test with the same numbers allows 1 second.
- Proved, and restored: 9 parts were broken on purpose (suspended and deleted managers, capitals, a unique order, access, a missing Group, a deleted Group). 7 of them made a test fail. The unique order wasn't noticed, so its test now checks the order too. The access rule of one endpoint wasn't noticed either, because the address `/api/v1/admin/**` refuses Users as well; a rule that lets only Users in does fail the tests.
- Existing tests changed: `AdminActionRecordTest` has the new search on its two lists of searches. The made-up Group of the frontend tests has `isDeleted`.
- ⚠️ Owner (for review): Admins always see the email address of a manager, also if that manager has a Station. Managers see only one of the two. Recommended: keep it, because Admins search by address and see it in the list of Users anyway.
- Reused: `SortRules`, the pattern of `StationListRepository`, `GroupTextRecordService`, `NetTemplateRecordService`, `RollCallRecordService`.

## 2027-01-01 16:42 — T2 (sprint A3.7)
- Result: done (AC2, AC4 and AC6 on the server). Green: the backend's `clean verify`, 2041 backend tests (3 of them skipped), `npm run build`, `npm run lint`, 709 frontend tests. `npm run e2e` and `npm run e2e:setup` run after T3.
- What changed: nine endpoints for changes below `/api/v1/admin/groups/{groupId}`, seven new kinds of Admin actions, and migration V43 with one email template. `GroupInvitationService` now also serves Admins. The record services of A3.3 do the work, so versions, the lock and the limits are the same as for managers.
- For the next agent (T5). Every change needs a recent code (403 `RECENT_CODE_REQUIRED`):
  - `changeGroupNames` (`PUT /names`) takes `name`, `groupType`, `callsign` and `version`, and answers the changed Group. Website and description can't be sent; if someone sends them anyway, they are ignored. 422 `GROUP_TYPE_UNKNOWN` if the type is neither the present one nor a default one. So the field should offer the default ones (`getDefaultEntries` of T3) and the present one, and not free text.
  - `restoreGroup` (`POST /restore`) answers the Group. No error if another Admin restored it first.
  - `addGroupFrequencyAsAdmin`, `changeGroupFrequencyAsAdmin`, `reorderGroupFrequenciesAsAdmin`, `removeGroupFrequencyAsAdmin`: paths below `/frequencies`, bodies, answers and errors are those of A3.3. Bands to offer: the default ones and those that the Group uses.
  - `inviteGroupManagerAsAdmin` (`POST /manager-invitations`), `withdrawManagerInvitationAsAdmin`, `removeGroupManagerAsAdmin`: as in A3.2 and A3.3, also the errors `CALLSIGN_NOT_CLAIMED`, `ALREADY_MANAGER`, `TOO_MANY_INVITATIONS` and `LAST_MANAGER`.
  - A deleted Group answers 404 to every change but `restoreGroup`. The page should show only "Restore" then. After a 404, load the Group again: another manager may have deleted it.
  - There is no endpoint to delete a Group or to change anything else, and `AC3_whatAnAdminMustNotChangeHasNoEndpoint` lists the allowed changes.
- Two at once: two Admins, or an Admin and a manager, can't remove the last two managers. Two Admins who restore a Group at once record it once. Deleting a User account doesn't lock the Group, as before (spec A3.1 §5.4), and the two can't wait for each other, because neither needs a lock that the other holds.
- Found on the way: the test with 5,000 Groups took 23 seconds in one full run. PostgreSQL still planned for an almost empty table, because all rows had been added a moment before. The test now updates these statistics first. In real use PostgreSQL does that by itself about a minute after many rows were added.
- Proved, and restored: 13 parts were broken in two rounds (recent code, lock of the Group, versions, last manager, the type of an Admin, "added by", the record and its detail, the right email, the lock for restoring, the description). The tests of 12 failed. The last one was an extra save without effect, which is removed.
- Existing tests changed: `IntegrationTest` can update the statistics. `CreateGroupDialog.test.tsx` has `isDeleted` in a made-up Group. No check was changed.
- ⚠️ Owner (for review):
  1. Nobody is told by email when an Admin restores a Group or removes a manager, because the spec names no such email. Recommended: leave it for now. The Group simply appears on My Groups again.
  2. An Admin can only choose a default Group Type, because a typed one belongs to the User who typed it. An Admin who needs another one can add it to the default ones (T3). Recommended: keep it.
  3. A manager whom an Admin adds by callsign gets an email of its own: "An NCM Admin added you …". The one of A3.2 says that a manager did it. Recommended: keep it.
  4. The limits of invitations (20 per hour for each sender, 3 for each receiver) hold for each Admin too. Recommended: keep it.
  5. The record says which User was added or removed, by ID. For an invitation by email it only says that there was one, because the address mustn't be there.
  6. An Admin sees the open invitations as the managers do. One of someone who was removed stays in the list for up to 7 days though it doesn't work any more (A3.3).
- Reused: `GroupRecordService`, `GroupFrequencyRecordService`, `GroupManagerRecordService`, `EmailLimitService`, `BackgroundEmailService`, `WaitingRequests`, `TestAdminActions`.

## 2027-01-01 17:06 — T3 (sprint A3.7)
- Result: done (AC5 and AC6 on the server, and the open point of A3.4 in the browser). Green: `./mvnw clean verify` as one command, 2052 backend tests (3 of them skipped) and 712 frontend tests, `npm run e2e` (62 passed), `npm run e2e:setup` (24 passed). The local stack is rebuilt and healthy, and its volumes are kept. Not looked up in its database: that V43 is applied there. No migration was needed for this task.
- What changed: `DefaultEntryController` with four endpoints at `/api/v1/admin/default-entries`, one service for all three lists, and three new kinds of Admin actions.
- For the next agent (T6, T5):
  - `kind` is a query parameter of all four: `GROUP_TYPE`, `NET_TYPE` or `BAND`.
  - `getDefaultEntries` (`GET ?kind=`): all of them in their order, each with `id`, `name` and `version`. T5 can use it for the choice of types and Bands too.
  - `addDefaultEntry` (`POST ?kind=`, 201) and `renameDefaultEntry` (`PUT /{entryId}?kind=&version=`) take `name` (at most 50 characters) and answer the saved one. `removeDefaultEntry` (`DELETE /{entryId}?kind=&version=`) answers 204.
  - Errors: 400, 403 `RECENT_CODE_REQUIRED`, 404 if it was removed (or is a custom one), 409 `CONFLICT`, 422 `DEFAULT_ENTRY_EXISTS`.
  - The question before removing should say that the entry stays where it is used. The API doesn't say how many Groups use it.
  - New in answers: `isRemoved` for each Net Type and Band of a Net Template, and `isBandRemoved` for each frequency of a Group.
- **Open point of A3.4, settled:** the Net Template editor and the frequencies of a Group don't offer a removed Band or Net Type any more, also if the Group uses it elsewhere. Where it is used already, it stays and can be saved again. Typing its name creates an own entry of that User, as for any other name.
- **Same names:** an Admin can add a default entry with the name that a User typed before. That User keeps the own one and sees only that one. Until now no list could have both.
- Two Admins at once take turns for each list, so the same name isn't added twice.
- Bands have only a name and a place in the list. Frequencies belong to Groups and Net Templates.
- Tried by breaking the code on purpose, and restored: 13 parts on the server, in two rounds of several parts at once, and 2 in the browser. Tests failed in both rounds and for both browser parts. Because the server parts were broken together, this doesn't prove each one alone. Only the place of removed entries was also tried alone. Not proved: that renaming an entry to its own name in other capitals is covered, because another failure in the same test hid it.
- Existing tests changed, no check removed: the made-up Net Templates and frequencies of the frontend tests have the new fields. `AdminGroupEndpointAccessIntegrationTest` (T1) covers the new endpoints.
- Not checked: Linux and random orders of the backend tests (T8 does that), how the new email looks, real emails.
- ⚠️ Owner (for review):
  1. The order of the default entries can't be changed, because AC5 names only adding, renaming and removing. So a new Group Type stands after "Other". Recommended: add "Up" and "Down" later, if that bothers you.
  2. A new name shows at once in every Group and Net Template that uses the entry. Recommended: keep it. In M.A4, decide whether old nets should keep the old name.
  3. Nothing stops an Admin from removing all default Bands. Managers could then add no frequency to a Group, unless it uses a Band already. Recommended: leave it, because an Admin can add Bands again at any time.
  4. A removed entry can't be brought back in the portal. Adding its name again makes a new entry, and Groups that used the old one keep the old one. Recommended: leave it.
- For T7: `docs/ROADMAP.md` and the follow-up "Groups needs its page in the admin portal" are unchanged until the pages exist. The spec's §6 has the decisions of T1 to T3.
- Reused: `DefaultOrCustomEntryRepository`, `GroupVersions`, the lock pattern of A3.4, `useNetChoices`, `FrequencyEditor`.

## 2027-01-01 17:18 — T4 (sprint A3.7)
- Result: done (AC1, AC7). Green: `npm run build`, `npm run lint`, 716 frontend tests, `npm run e2e` (63 passed), `npm run e2e:setup` (24 passed). The stack is rebuilt, its volumes are kept. The backend didn't change, so its tests weren't run again.
- What changed: the page `/admin/groups` with search, three filters, sorting and paging by the server, and "Groups" in the menu opens it. Names become links in T5, when the page of a Group exists.
- Looked at: 1280 pixels in Day mode and 320 in Night mode. "Managers" was broken into two lines at 320, because its filter had long texts. They are shorter now. That change came after the browser tests, which don't read these texts.
- Existing tests changed: `AdminLayout.test.tsx` expects "Groups" as a link (AC7).
- Reused: `ListTable`, `useTableState`, `TableSearch`, `TableFilter`, the pattern of the Users page.

## 2027-01-01 17:54 — T5 (sprint A3.7)
- Result: done (AC2, AC3, AC4, and AC6 in the browser). Green: `npm run build`, `npm run lint`, 736 frontend tests, `npm run e2e` (70 passed), `npm run e2e:setup` (25 passed). The stack is rebuilt, its volumes are kept. The backend didn't change.
- What changed: the page `/admin/groups/{id}` with the sections of the page for managers.
  - **One set of parts for both pages:** `useGroupAccess` says who is asking, which endpoints and query key count, and how a change runs. Without a provider it is the manager, so the User's pages work as before. `AdminGroupAccess` provides the one of an Admin and asks for a recent code in the middle of a change.
  - **What an Admin can't change** is not in `GroupEndpoints`, so a shared part can't call it. Read-only sections have a notice that says how to act as a manager, and no buttons. `EntryList` and the read-only `ShownEntries` share their table.
  - **Restoring:** the message names the managers who can open the Group again, and says that old invitations stay ended.
- Caches: an Admin's data is below the portal's key and a User's Groups below theirs. Each is removed when the visitor changes, and starting or stopping to act as a User loads the page anew. The real flow checks that an Admin sees what they changed as a User.
- If two changes wait for a code at once, one code answers both. Before, the first one would have waited forever. This is in the shared `useRecentLogin`.
- The real flow (`e2e/empty-stack/adminGroups.spec.ts`): an Admin finds a Group by its manager's address, changes it with a code in between, adds a manager by callsign, restores the Group after its manager deleted it, acts as the manager and sees the change, and the record has no names. Its Admin comes from an invitation that the test puts into the database, because the first Admin's app secret is known only to another process.
- Looked at: screenshots at 1280, 375 and 320 pixels in both modes, and the new email as it arrives in the email stand-in: right text, one working link to My Groups.
- Proved, and restored: 10 parts were broken on purpose, one at a time. Each time a test failed.
- Existing tests changed: messages say "Someone else" instead of "Another manager" (also in `groups.spec.ts`), because an Admin can now be the one who changed a Group first. Steps that two real-flow files need moved to `steps.ts`. No check was removed.
- ⚠️ Owner (for review):
  1. If someone deletes a Group while an Admin types in its page, the page turns to read-only and the typed text is lost. Recommended: leave it, because it is rare and the text couldn't be saved.
  2. The read-only notice leads to the list of Users, not directly to a manager, because addresses must not hold an email address. The email addresses are in the section "Group Managers". Recommended: leave it.
- Reused: the sections of A3.3 to A3.5, `useVersionedForm`, `ConflictNotice`, `CompleteListTable`, `RichText`, `RecentLoginDialog`.

## 2027-01-01 18:03 — T6 (sprint A3.7)
- Result: done (AC5 and AC6 in the browser). Green: `npm run build`, `npm run lint`, 752 frontend tests, `npm run e2e` (74 passed), `npm run e2e:setup` (25 passed). The stack is rebuilt, its volumes are kept. The backend didn't change.
- What changed: the page `/admin/groups/types`, opened by a button above the list of Groups. It has a section for Group Types, Net Types and Bands, each with its own address and a dialog with its own address to create one. The tables show the order in which managers see the entries. The question before removing says that the entry stays where it is used.
- Code, 409 and unsaved names: a recent code is asked for in the middle of the change. If another Admin renamed the entry first, both names are shown. Closing a dialog with a typed name asks first.
- The real flow goes on here: an Admin adds a Group Type, a manager can choose it and uses it, and after the Admin removed it, the Group keeps it and nobody is offered it anymore.
- Looked at: screenshots at 1280, 375 and 320 pixels in both modes.
- Proved, and restored: 4 parts were broken on purpose, one at a time. Each time a test failed.
- Existing tests changed: `routes.test.tsx` knows the three new addresses. No check was changed, but the real flow of T5 got one more step and its name `AC5`.
- Reused: `EntryList`, which can now also say "Remove" and take another first order, `EntryFormDialog`, `useEntrySave`, `SectionedPage`, `AdminGroupAccess`.

## 2027-01-01 18:03 — T7 (sprint A3.7)
- Result: done. Documents only, so no tests were run for this commit. T8 runs all of them.
- What changed: the follow-up "Groups needs its page in the admin portal" is removed from TASKS.md, because the page exists. ROADMAP and the sprint plan say that A3.1 to A3.5 are done and that A3.7 is built with its review open.
- M.A3 isn't called done yet: the review (T9) and its fixes (T10) are open, and A3.6 comes with M.A6.
- Reused: nothing.

## 2027-01-01 18:35 — T8 (sprint A3.7)
- Result: done. Green on `812c185`, and after it only documents changed: `./mvnw clean verify` (2052 backend tests, 3 of them skipped, and 752 frontend tests), `./mvnw verify` in a Linux container with a clean clone (the same numbers), the backend tests in two random orders (23 and 71), `npm run e2e` 74 passed, `npm run e2e:setup` 25 passed. The API client is up to date. The local stack has the newest code and kept its volumes.
- What changed: documents only. The spec says "Built, review open", and its §6 has what was decided while building. T9 and T10 stay open.
- Tests per criterion. The names have the number, such as `A37_AC1` in `e2e` and `AC1` elsewhere:
  - AC1: `GroupManagementServiceIntegrationTest`, `AdminGroupsPage.test.tsx`, both `adminGroups.spec.ts`
  - AC2: `AdminGroupChangesIntegrationTest`, `AdminGroupInvitationIntegrationTest`, `AdminGroupPage.test.tsx`, both `adminGroups.spec.ts`
  - AC3: `AdminGroupEndpointAccessIntegrationTest` (no other endpoint exists), `AdminGroupChangesIntegrationTest`, `GroupManagementServiceIntegrationTest`, `AdminGroupPage.test.tsx`, both `adminGroups.spec.ts`
  - AC4: `AdminGroupChangesIntegrationTest`, `AdminGroupPage.test.tsx`, `e2e/empty-stack/adminGroups.spec.ts`
  - AC5: `DefaultEntryManagementServiceIntegrationTest`, `DefaultEntriesPage.test.tsx`, both `adminGroups.spec.ts`
  - AC6: `AdminGroupEndpointAccessIntegrationTest`, `AdminGroupChangesIntegrationTest`, `AdminGroupInvitationIntegrationTest`, `DefaultEntryManagementServiceIntegrationTest`, `AdminGroupPage.test.tsx`, `DefaultEntriesPage.test.tsx`, both `adminGroups.spec.ts`
  - AC7: `AdminLayout.test.tsx`, both `adminGroups.spec.ts`
- Looked at: pictures of the list, the Group page with its sections, a deleted Group, two read-only dialogs, and the page for types and Bands, at 1280, 375 and 320 pixels. Not every page was looked at in every size and mode.
- Not checked: Firefox, Safari, a real phone, a screen reader, real emails.
- ⚠️ Owner (for review): nothing new. The open points are in the entries of T1, T2, T3 and T5.
- Reused: nothing new.

## 2027-01-01 18:41 — T9 (sprint A3.7)
- Result: done. Findings only, in `REVIEW.md`: 1 medium, 3 low. No code changed, so `./mvnw verify` wasn't run for this commit.
- The medium one: if an Admin renames a default Group Type while a manager has the Group's page open, the manager's next save brings the old name back as the manager's own type, without a message. The same can happen to the Net Type and Bands of a Net Template.
- The open question of T3 is settled: a test does cover renaming an entry to its own name in other capitals.
- For T10: the suggested fixes weren't tried. Finding 1 changes the API, so the API client must be generated again.
- Temporary tests and one deliberate break of the code are removed.
- ⚠️ Owner (for review): nothing new.
- Reused: nothing.

## 2027-01-01 19:20 — T10 (sprint A3.7)
- Result: done. All 4 findings of the review are confirmed and fixed, none is rejected. A3.7 is done, and with it M.A3, but for A3.6, which comes with M.A6.
- Green on the final code: `./mvnw clean verify` (2059 backend tests, 3 of them skipped, and 762 frontend tests), `npm run e2e` (74 passed), `npm run e2e:setup` (25 passed), `./mvnw verify` in a Linux container with a clean clone (the same numbers, API client up to date), and the backend tests in a random order (58). Only this entry came after them. The local stack is rebuilt and healthy, and its volumes are kept.
- What changed (details beside each finding in `REVIEW.md`):
  - **Finding 1:** whatever nobody touched is sent with the ID that it was loaded with, so a new name can't turn it into another entry. This covers the Group Type for managers and Admins, and the Net Type and Bands of a Net Template. Frequencies of a Group were right already and now have tests. The API changed: `groupTypeId` in `GroupResponse`, `groupType` with an ID or a name in `ChangeGroupInformationRequest`, and only `groupTypeId` in `ChangeGroupNamesRequest`.
  - **Finding 2:** one code also counts for a change that starts to wait while the code is checked.
  - **Finding 3:** if the managers can't be loaded, the message after restoring says nothing about them.
  - **Finding 4:** all 10 searches of the admin portal answer 400 to a character that the database refuses. One test finds every search itself, also new ones.
- Proved, and restored: each fix was taken out, and its tests failed. In the browser: the ID of the loaded Group Type; the loaded entries of a Net Template, as a whole, after a conflict, and after it was deleted; findings 2 and 3. On the server: the check that a Group Type can be chosen, keeping the present one, and `@PlainText` for Users and for Stations. The other searches weren't tried one by one.
- Existing tests changed, because the API has IDs now. No check was removed:
  - `AdminGroupChangesIntegrationTest`, `GroupInformationIntegrationTest` and the two `…EndpointAccessIntegrationTest` send the new form of the Group Type. That an Admin can write the name in other capitals isn't tried any more, because an Admin sends no name. The empty Group Type moved from `AC2_wrongValuesAreRefused` to `AC2_aWrongGroupTypeIsRefused`, which has more cases.
  - `GroupInformation.test.tsx` and `AdminGroupPage.test.tsx` expect the new body. The made-up Groups, also in `e2e`, have `groupTypeId`.
  - The real flow `e2e/empty-stack/adminGroups.spec.ts` also renames the Group Type while the manager's page is open.
- Documents: `docs/UI.md` §9 has the rule for entries that are shown by name. TASKS.md has two follow-ups for M.A4 that were only in this file (old nets and renamed entries; callsigns with a slash), and item 6 no longer points to a review that was replaced.
- Not checked: Firefox, Safari, a real phone, a screen reader, real emails. No new screenshots, because no page looks different.
- ⚠️ Owner (for review). Nothing blocks the merge.
  1. If someone newly picks an entry by its name, an Admin renames it, and the page loads the new names before saving, the old name counts as typed and becomes an own entry of that User. The same can happen while a new Group is being created, there also without loading. Recommended: accept it. It needs a rename within those minutes, nothing that was saved changes, and NCM can't tell such a name from a typed one without a new kind of field.
  2. A search text with an invisible character, for example pasted from another program, gives an error now and no longer an empty list. Recommended: keep it, because an empty list would say wrongly that nothing exists.
- Reused: `ChosenOrTypedRequest` and the lookup of A3.4, `useVersionedForm`, `@PlainText`, `GroupVersions`.
