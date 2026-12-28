# TASKS — Sprint A1.3_2026-12-28: Email Service

**Spec:** `docs/specs/M.A1/A1.3-email-service.md` (owner decisions and acceptance criteria are in its §7)  **Branch:** `sprint/A1.3_2026-12-28`
Do tasks in order. One task = one commit (`A1.3: <what changed>`). Done = `./mvnw verify` green.
"Prove" = break the guardrail on purpose, confirm the failure, remove the breakage, record it in PROGRESS.md. Never commit the breakage.

- [x] **T0. Sprint setup.** Branch, this file, spec §7 (owner decisions + acceptance criteria), PROGRESS entry with the dependency approval.

- [x] **T1. Global layered package tree.** Move `system/*` into `com.ncm.app.controller`, `app.service` and `app.dto`, and `common/*` into `app.exception`. Tests move with them. Rewrite `ArchitectureTest` as layer rules (owner-approved gate change): controller → service, dto; service → dao, model, dto, util, exception; dao → model; task → service; public service methods never return `model` types; `exception` depends on no other layer. Keep the field-injection, `@SuperBuilder` and DTO-record rules. Prove each new rule. Update ARCHITECTURE §3.3, §4.1, §4.2, §4.4, §5.6 and CLAUDE.md. Regenerated API client must be unchanged. *(Spec §3.1; AC1)*

- [x] **T2. Migration-only entry point (decision 0002, option C).** `app.config.DatabaseMigration`: a plain `main` that runs Flyway's Java API and exits, without Spring. The `migrate` service (dev and prod Compose) starts it through `PropertiesLauncher -Dloader.main=…`. `IntegrationTest` migrates through the same class. Mark decision 0002 as built. *(AC2)*

- [x] **T3. `ncm_config` database.** New init script: database `ncm_config`, schema `config`, roles `ncm_config_migrator` and `ncm_config_app`; `ncm_app` can't connect. Migrations in `db/config-migration`, applied by `DatabaseMigration`. Second `DataSource` with `JdbcClient` (no JPA); the JPA datasource stays `@Primary`. Env vars `NCM_CONFIG_DB_URL`, `NCM_CONFIG_APP_PASSWORD`, `NCM_CONFIG_MIGRATOR_PASSWORD` (migrate only) in `.env.example` and Compose (`${VAR:?}`). Integration tests for the role isolation. README: existing dev volumes need `docker compose down -v`. *(Spec §3.2; AC2, AC3)*

- [x] **T4. Encrypted External Service Keys.** `KeyEncryption` (JDK AES-256-GCM, random 12-byte nonce, key name as associated data), key from `NCM_CONFIG_ENCRYPTION_KEY` (32 bytes, base64); startup fails if missing or invalid. Tables `external_service_key` and append-only `external_service_key_change`. `ExternalServiceKeyService`: `updateKey`, `requireKeyValue` (`EXTERNAL_SERVICE_KEY_MISSING`), `listKeyStatuses` (never the value). Key names are an enum. Values held in a masked `SecretValue`. *(Spec §3.2; AC4–AC7)*

- [x] **T5. Email templates (Mustache).** Add `spring-boot-starter-mustache` (owner approved 2026-12-28). Migration: `email_template` + seeded accessible layout. `EmailTemplateRenderer` (escaped values, layout partial from the DB). `EmailTemplateService`: `listTemplates`, `getTemplate`, `updateTemplate` (409 on version conflict), `previewTemplate`. *(Spec §3.3 constraints, deliverable 1; AC8, AC9)*

- [x] **T6. Email log.** Migration: `email_log`. `EmailLogService`: `recordPending`, `markSent`, `markFailed` (short transactions), paginated `searchEmailLogs` (recipient, status, template, date range, batch ID). Syslog lines carry IDs only. *(Spec deliverable 2; AC10, AC11)*

- [x] **T7. SMTP2Go client + `EmailService`.** `Smtp2GoClient` on `RestClient` (base URL property; API key read from `ExternalServiceKeyService` per call). Check the request/response format against SMTP2Go's docs. `sendEmailBasic`, `sendEmailTemplate`, attachments, attachment size limit. Tests with `MockRestServiceServer`. *(Spec §3.3; AC6, AC12–AC14, AC16)*

- [x] **T8. Bulk send.** `sendBulkEmailTemplate`: one email per recipient, shared batch ID, continues after a failure, returns a summary. *(Spec §3.3; AC15)*

- [x] **T9. Docs + final check.** ARCHITECTURE §1, §6, §8.1, §12; `.env.example`; README; spec §7; ROADMAP A1.3 status; follow-ups below. `./mvnw verify`, Docker stack from an empty volume, `npm run e2e`. Confirm every AC has a test or a recorded proof.

## Handoff workplan (written 2026-12-28 after T6, for the next session)
T0–T6 are done and committed on `sprint/A1.3_2026-12-28` (one commit each, `./mvnw verify` green at 98 backend tests). **Start at T7.** Read the A1.3 spec §7 and the PROGRESS.md entries T0–T6 first; they hold every decision made so far.

### Facts confirmed in this sprint (rely on them)
- **Layers** (ARCHITECTURE §4.1/§4.4, enforced by `ArchitectureTest`): `controller → service, dto`; `service → dao, model, dto, config`; `dao → model, config`; `model` only for `service`/`dao`; `dto` not usable by `model` or `dao`. So: enums used by entities live in `model` and DTOs expose them as `String`; query filters for `dao` are records in `model` (see `EmailLogFilter`). Email code uses topic subpackages `service/email`, `dto/email`, `model/email`, `dao/email`.
- **MapStruct mappers** are package-private interfaces in the service subpackage (`EmailTemplateMapper`, `EmailLogMapper`). Ignore unmapped target fields explicitly with `@Mapping(ignore = true)`.
- **Services the email code calls (already built):**
  - `ExternalServiceKeyService.requireKeyValue(ExternalServiceKeyName)` → `SecretValue`, or throws `BusinessRuleException` `EXTERNAL_SERVICE_KEY_MISSING`. Keys: `SMTP2GO_API_KEY`, `SMTP2GO_SENDER_ADDRESS`. Read it on every send (that is AC6 hot reload); never cache, never log the value.
  - `EmailTemplateService.renderTemplate(templateKey, Map<String, ?> values)` → `RenderedEmail(subject, htmlBody, textBody)`, already wrapped in the layout. Throws `NotFoundException` or `BusinessRuleException` (`EMAIL_TEMPLATE_VALUE_MISSING`).
  - `EmailLogService.recordPending(PendingEmail)` → `UUID`; `markSent(id, providerEmailId)`; `markFailed(id, safeReason)`. Each is its own transaction. The failure reason goes only to the database.
- **Integration tests** extend `com.ncm.IntegrationTest` (one shared container and context). Keep tests independent with unique keys (`"test-" + UUID.randomUUID()`). Test-only data goes in `db/testmigration` (ncm) or `db/config-testmigration`. Prove log hygiene with `OutputCaptureExtension`.
- **Flyway placeholder replacement is off** (`DatabaseMigration`), so migrations may contain `${`.
- **Git Bash:** prefix `docker compose exec … /path` with `MSYS_NO_PATHCONV=1`. The local `.env` already has all `NCM_CONFIG_*` variables. Python isn't installed: use `perl`/`sed` or the Edit tool.
- `./mvnw verify` takes several minutes; running it in the background is fine.

### T7 steps
1. **Check SMTP2Go's API before coding** (web-fetch https://developers.smtp2go.com/docs/send-an-email). Expected, **not yet verified**: `POST https://api.smtp2go.com/v3/email/send`, API key in header `X-Smtp2go-Api-Key`, JSON `sender`, `to[]`, `cc[]`, `bcc[]`, `subject`, `html_body`, `text_body`, `attachments[{filename, fileblob (base64), mimetype}]`, `custom_headers[{header, value}]` for Reply-To; the response has `data.email_id`, `data.succeeded`, `data.failed`. Also record its size limit (for Q6) in PROGRESS.
2. `application.yml`: non-secret `ncm.smtp2go.base-url: https://api.smtp2go.com/v3`.
3. DTOs in `dto/email`:
   - `EmailDetails`: to, cc, bcc, replyTo, an optional `from` (default: the `SMTP2GO_SENDER_ADDRESS` key), and attachments.
   - `EmailAttachment(fileName, contentType, byte[] content)`.
   - `EmailBody(subject, htmlBody, textBody)`, needing at least one of the two bodies.
   - Request and response records for the SMTP2Go JSON, kept package-private in the client if possible.
4. `service/email/Smtp2GoClient` (`@Component`):
   - `RestClient` built from the injected `RestClient.Builder` plus the base URL.
   - Reads the API key per call and returns the provider email ID.
   - A non-2xx response, or `failed > 0`, becomes an exception carrying only safe text (HTTP status), never addresses or the key.
5. `service/email/EmailService`: `sendEmailBasic(EmailDetails, EmailBody)` and `sendEmailTemplate(EmailDetails, templateKey, values)`, each returning the email log ID.
   - Before sending: validate that there is at least one recipient, and that the total attachment size is within one constant (`EMAIL_ATTACHMENTS_TOO_LARGE`, AC16).
   - Then: `recordPending` → client → `markSent`, or `markFailed` then throw.
   - **No `@Transactional`** on the send methods, so no transaction is open during the HTTP call.
6. **Decided (owner, 2026-12-28): a failed send throws a new `app.exception.ExternalServiceException(code, message)`.** `GlobalExceptionHandler` maps it to **HTTP 502** with code `EMAIL_NOT_SENT` and a fixed, generic detail; SMTP2Go's own error text goes only into the email log's failure reason. Add a handler test (status, code, fixed detail, no provider text), and add the exception to ARCHITECTURE §5.6 and the §5.2 table (owner approved the doc change). A bulk send (T8) catches this exception per recipient.
7. Tests:
   - `Smtp2GoClientTest`: unit test with `MockRestServiceServer.bindTo(RestClient.builder())`. Covers the request JSON, the key header, base64 attachments, and error mapping. AC6: change the key between two sends and expect the new header value.
   - `EmailServiceIntegrationTest`: real database; set keys through `ExternalServiceKeyService.updateKey`; replace the client with `@MockitoBean`. Covers AC12 basic HTML and text with attachments, AC13 template, AC14 failure logged `FAILED` and thrown, AC16 oversize refused before any log row. JaCoCo needs ≥ 80% on `*Service`.

### T8 steps
- `EmailService.sendBulkEmailTemplate(BulkEmailRequest)`. The request holds the template key, shared details (from, replyTo, attachments) and a list of recipients, each with an address and its own values.
- One batch ID (`UUID`) is passed into each `PendingEmail.bulkBatchId`. Every recipient is sent individually with no Cc/Bcc of the others.
- A recipient's failure is caught (only the domain exception from T7) and the batch carries on.
- Returns `BulkEmailResult(batchId, sentCount, failedEmailLogIds)`.
- Reuse T7's single-send path through a private method; don't duplicate it (CPD fails the build).
- Tests for AC15: batch ID on every log, per-recipient isolation, partial failure.

### T9 steps
- ARCHITECTURE:
  - §1 Email row: "SMTP2Go HTTP API (Spring `RestClient`); Mustache templates (jmustache, map-only lookups)".
  - §6: the `ncm_config` database, its roles, AES-256-GCM, the audit table.
  - §8.1: `NCM_CONFIG_ENCRYPTION_KEY`; its placeholder is invalid on purpose.
  - §12: `migrate` runs `DatabaseMigration` for both databases.
  - §4 is already updated (T1).
- Spec §7: add the T5/T6 decisions from PROGRESS (map-only collector, layout wrap via `{{{body}}}`, Flyway placeholders off, filter record in `model`, enums as text in DTOs, the narrowed ArchUnit rule) and T7/T8 decisions. Set the status to done.
- ROADMAP A1.3: done, with the note "keys endpoint → A2.7".
- Final checks:
  - `./mvnw verify`, then `docker compose up -d --build --wait`, then `npm run e2e`.
  - Optionally a fresh-volume check: **ask before `docker compose down -v`**.
  - Confirm every AC1–AC16 has a named test or a recorded proof, and list any gap in PROGRESS.
  - Add a PROGRESS summary with all ⚠️ owner items.

### Open ⚠️ owner items so far
- (Confirmed by the owner, 2026-12-28) The `AC1_servicesNeverReturnModelClasses` rule is narrowed to public classes (T6).
- (Solved, 2026-12-28) An existing server volume gets `ncm_config` from the `database-setup` step.
- Keep a master copy of `NCM_CONFIG_ENCRYPTION_KEY`; rotating it isn't built (T4).
- See "Needs owner" below.

## Needs owner
- Q2: Real design token values (placeholders until then).
- After push: confirm CI green (AC13 of A1), then make the CI check required on `main`; then set A1.1/A1.2 to done.
- Planning A2.1 + A2.2 needs these answers (the build order, and code and link lifetimes, are decided; see the specs):
  - Q8: How long does a station sign-in cookie last? Spec A2.2 §3.4 says 7 days; ARCHITECTURE §8 says no expiry. Recommended: 7 days, because a shorter life is safer; then update ARCHITECTURE.
  - Q9: Are Admins separate accounts or Users with an Admin role? Spec A2.2 §3.1 lists separate Admin accounts; DOMAIN says a User is the only thing that can log in. Recommended: one User account type with a role, so there is one login to secure; then update DOMAIN and the spec.
  - Q10: How do unauthenticated licensees work: a temporary User, or their own token record? Spec A2.2 §3.4 asks for a proposal, and ARCHITECTURE §8 already describes a token record per station. Recommended: the token record, because they have no password and no account.
  - Q11: How does the first Admin get in? Admins must use 2FA, but email codes need the SMTP2Go keys, which only an Admin can enter. Recommended: the first Admin sets up an authenticator app (TOTP) at first login. Their initial password comes from an environment variable and must be changed at first login.
  - Q12: Dependency approvals: Spring Security, Spring Session JDBC and Bean Validation starters, a TOTP library, and possibly a QR code library and the frontend form libraries named in ARCHITECTURE §1.
  - Q13: UI designs for sign-up, login, password reset, 2FA, /account and the keys page. Only `signin-popup.png` exists in the A2 spec folder. Q2 (colours and spacing) belongs with this.

## Follow-ups
Carry this section and any open "Needs owner" items into the next sprint's TASKS.md; they are not recorded anywhere else.

- A2.1 (owner, 2026-12-28; was A2.7): admin REST endpoint and page for External Service Keys, with admin authorization in the service and the "recent 2FA" check on `ExternalServiceKeyService`.
- First sprint that can enter the SMTP2Go keys: send one real email with an attachment through SMTP2Go. A1.3 was tested only against a mock server.
- A2.7: authorization on `EmailTemplateService` and `EmailLogService` when their admin endpoints are added.
- A2.1: email 2FA codes use `EmailService` (A1.3). Send after the transaction commits: `EmailService` refuses to run inside one (decision 0003). Emails also need the two SMTP2Go keys in the database, and nothing can enter them until the keys endpoint exists.
- First endpoint that returns a `Location` header: set `server.forward-headers-strategy` so links use the public HTTPS address (nginx already sends the headers).
- Production deployment: the Let's Encrypt private key must be readable by nginx, which runs as user 101.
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
- Production deployment: `docker-compose.prod.yml` was rehearsed locally with a self-signed certificate (2026-12-28). It has never run on the server with a real domain and certificate.

## Blocked
- (none)
