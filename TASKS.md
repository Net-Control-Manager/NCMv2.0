# TASKS — Sprint A1.3_2026-12-28: Email Service

**Spec:** `docs/specs/M.A1/A1.3-email-service.md` (owner decisions and acceptance criteria are in its §7)  **Branch:** `sprint/A1.3_2026-12-28`
Do tasks in order. One task = one commit (`A1.3: <what changed>`). Done = `./mvnw verify` green.
"Prove" = break the guardrail on purpose, confirm the failure, remove the breakage, record it in PROGRESS.md. Never commit the breakage.

- [x] **T0. Sprint setup.** Branch, this file, spec §7 (owner decisions + acceptance criteria), PROGRESS entry with the dependency approval.

- [x] **T1. Global layered package tree.** Move `system/*` into `com.ncm.app.controller`, `app.service` and `app.dto`, and `common/*` into `app.exception`. Tests move with them. Rewrite `ArchitectureTest` as layer rules (owner-approved gate change): controller → service, dto; service → dao, model, dto, util, exception; dao → model; task → service; public service methods never return `model` types; `exception` depends on no other layer. Keep the field-injection, `@SuperBuilder` and DTO-record rules. Prove each new rule. Update ARCHITECTURE §3.3, §4.1, §4.2, §4.4, §5.6 and CLAUDE.md. Regenerated API client must be unchanged. *(Spec §3.1; AC1)*

- [x] **T2. Migration-only entry point (decision 0002, option C).** `app.config.DatabaseMigration`: a plain `main` that runs Flyway's Java API and exits, without Spring. The `migrate` service (dev and prod Compose) starts it through `PropertiesLauncher -Dloader.main=…`. `IntegrationTest` migrates through the same class. Mark decision 0002 as built. *(AC2)*

- [x] **T3. `ncm_config` database.** New init script: database `ncm_config`, schema `config`, roles `ncm_config_migrator` and `ncm_config_app`; `ncm_app` can't connect. Migrations in `db/config-migration`, applied by `DatabaseMigration`. Second `DataSource` with `JdbcClient` (no JPA); the JPA datasource stays `@Primary`. Env vars `NCM_CONFIG_DB_URL`, `NCM_CONFIG_APP_PASSWORD`, `NCM_CONFIG_MIGRATOR_PASSWORD` (migrate only) in `.env.example` and Compose (`${VAR:?}`). Integration tests for the role isolation. README: existing dev volumes need `docker compose down -v`. *(Spec §3.2; AC2, AC3)*

- [ ] **T4. Encrypted External Service Keys.** `KeyEncryption` (JDK AES-256-GCM, random 12-byte nonce, key name as associated data), key from `NCM_CONFIG_ENCRYPTION_KEY` (32 bytes, base64); startup fails if missing or invalid. Tables `external_service_key` and append-only `external_service_key_change`. `ExternalServiceKeyService`: `updateKey`, `requireKeyValue` (`EXTERNAL_SERVICE_KEY_MISSING`), `listKeyStatuses` (never the value). Key names are an enum. Values held in a masked `SecretValue`. *(Spec §3.2; AC4–AC7)*

- [ ] **T5. Email templates (Mustache).** Add `spring-boot-starter-mustache` (owner approved 2026-12-28). Migration: `email_template` + seeded accessible layout. `EmailTemplateRenderer` (escaped values, layout partial from the DB). `EmailTemplateService`: `listTemplates`, `getTemplate`, `updateTemplate` (409 on version conflict), `previewTemplate`. *(Spec §3.3 constraints, deliverable 1; AC8, AC9)*

- [ ] **T6. Email log.** Migration: `email_log`. `EmailLogService`: `recordPending`, `markSent`, `markFailed` (short transactions), paginated `searchEmailLogs` (recipient, status, template, date range, batch ID). Syslog lines carry IDs only. *(Spec deliverable 2; AC10, AC11)*

- [ ] **T7. SMTP2Go client + `EmailService`.** `Smtp2GoClient` on `RestClient` (base URL property; API key read from `ExternalServiceKeyService` per call). Check the request/response format against SMTP2Go's docs. `sendEmailBasic`, `sendEmailTemplate`, attachments, attachment size limit. Tests with `MockRestServiceServer`. *(Spec §3.3; AC6, AC12–AC14, AC16)*

- [ ] **T8. Bulk send.** `sendBulkEmailTemplate`: one email per recipient, shared batch ID, continues after a failure, returns a summary. *(Spec §3.3; AC15)*

- [ ] **T9. Docs + final check.** ARCHITECTURE §1, §6, §8.1, §12; `.env.example`; README; spec §7; ROADMAP A1.3 status; follow-ups below. `./mvnw verify`, Docker stack from an empty volume, `npm run e2e`. Confirm every AC has a test or a recorded proof.

## Needs owner
- Q2: Real design token values (placeholders until then).
- After push: confirm CI green (AC13 of A1), then make the CI check required on `main`; then set A1.1/A1.2 to done.
- Q5: How long should email logs be kept? Until decided, they are kept indefinitely (no deletion code).
- Q6: Maximum total attachment size per email. Until decided: one constant set to SMTP2Go's limit (checked in T7).

## Follow-ups
Carry this section and any open "Needs owner" items into the next sprint's TASKS.md; they are not recorded anywhere else.

- A2.7 (or A2.2, once Admins exist): admin REST endpoint and page for External Service Keys, with admin authorization in the service and the "recent 2FA" check on `ExternalServiceKeyService`.
- A2.7: authorization on `EmailTemplateService` and `EmailLogService` when their admin endpoints are added.
- A2.1: email 2FA codes use `EmailService` (A1.3).
- First endpoint that returns a `Location` header: set `server.forward-headers-strategy` so links use the public HTTPS address (nginx already sends the headers).
- Production deployment: the Let's Encrypt private key must be readable by nginx, which runs as user 101.
- First entity and repository (M.A2): repeat the `model`/`dao` layer proofs with a real `jakarta.persistence.Entity`, and remove `allowEmptyShould` from the `ArchitectureTest` rules that then have classes.
- A2.1 (Spring Security): the catch-all in `GlobalExceptionHandler` will also catch Spring Security's `AccessDeniedException` and `AuthenticationException` and return 500. Let them through to Spring Security (or map them to 403/401 with codes), with a test for each.
- First feature that stores a location: add `hibernate-spatial`.
- First request body: add `spring-boot-starter-validation`.
- `@hey-api/openapi-ts` update: remove the npm `overrides` block in `frontend/package.json` once it ships patched `cross-spawn`, `semver` and `js-yaml`. Dependabot won't update overrides.
- `@hey-api/openapi-ts` update: if it starts failing on a missing input file, remove the file check in `frontend/openapi-ts.config.ts` (R4).
- gitleaks update: the image version **and digest** are set by hand in `.githooks/pre-commit` and `.github/workflows/ci.yml`. Dependabot doesn't update them. Keep them identical.
- Node update: the version is set in three places: `frontend/pom.xml`, `.github/workflows/ci.yml` and `docker/frontend.Dockerfile`. Dependabot updates only the Dockerfile, so update the other two by hand in the same PR.
- Lombok update: check the jar's `flagUsage` keys for new annotations, and ban any that aren't on the ARCHITECTURE §4.7 allowed list in `backend/lombok.config` (R7).
- JDK update: the build prints JDK warnings from Lombok (`sun.misc.Unsafe`) and the Byte Buddy test agent. They're harmless on Java 25 but may break the build on a later JDK.
- Each review: check what ArchUnit can't. `@Setter` is used only on entities, and `@Builder` is never used on entities.
- Production deployment: nginx's port-80 server must serve `/.well-known/acme-challenge/` instead of redirecting it, or Let's Encrypt renewal fails.
- Production deployment: `docker-compose.prod.yml` has only been checked for valid configuration; it has never been run.

## Blocked
- (none)
