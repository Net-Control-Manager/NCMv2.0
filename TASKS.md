# TASKS — Sprint A2.1-A2.2_2026-12-28: Spring Security and User Accounts

**Specs:** `docs/specs/M.A2/A2.1-spring-security-setup.md`, `docs/specs/M.A2/A2.2-user-accounts.md` (acceptance criteria in §4 of each; owner decisions in A2.1 §5)  **Branch:** `sprint/A2.1-A2.2_2026-12-28`
Do tasks in order. One task = one commit, prefixed `A2.1:` or `A2.2:`. Done = `./mvnw verify` green, and `npm run e2e` too when the task adds pages.
Criteria without a feature code belong to the feature named in the step's heading.
"Prove" = break the guardrail on purpose, confirm the failure, remove the breakage, record it in PROGRESS.md. Never commit the breakage.

- [x] **T0. Sprint setup.** Branch, specs, TASKS.md, approved document changes, ROADMAP status, PROGRESS entry.

**Step 1: Spring Security (A2.1)**
- [x] **T1. Security base.** Starters, filter chain, CSRF in backend and frontend, 401/403/400 errors, endpoint list test, proxy headers. *(AC3, AC6, AC7, AC8)*
- [x] **T2. Sessions.** Spring Session JDBC tables, cookie settings and renewal, per-account time limits, ending all sessions of an account. *(AC4, AC5)*
- [x] **T3. Passwords and login pauses.** Encoder, password rules, leak check, failure counters, nginx limits. *(AC1, AC2, AC14)*
- [x] **T4. Second factor.** TOTP, encrypted secrets, recovery codes, factor authority, recent-2FA rule. *(AC9, AC10, AC11, AC13, AC15)*
- [x] **T5. Frontend base.** Real Day and Night tokens, shared button/field/panel/dialog, form setup, session query, protected routes. *(AC20, AC22)*

**Step 2: Admin accounts and login (A2.2)**
- [x] **T6. Admin accounts and login endpoint.** *(A2.2 AC3, AC4, AC5)*
- [x] **T7. First Admin.** Creation at startup, required setup, `.env.example`, Compose, CI, README. *(A2.2 AC1, AC2)*
- [x] **T8. Admin login and setup pages**, with a browser test. *(A2.2 AC2, AC4)*

**Step 3: External Service Keys (A2.1)**
- [x] **T9. Keys endpoint.** Admin check, recent 2FA, Admin in the audit. *(AC16, AC17, AC18)*
- [x] **T10. Keys page.** *(AC17, AC19)* The real email with an attachment is **still open**: see "Needs owner".

**Step 4: The rest of A2.2**
- [x] **T11. User accounts, one-use links and email templates.** *(A2.2 AC19, AC20)*
- [x] **T12. Sign-up endpoints.** *(A2.2 AC8, AC9)*
- [x] **T13. User login and 2FA endpoints, email codes.** *(A2.1 AC12; A2.2 AC11, AC12)*
- [x] **T14. Password reset for Users and Admins.** *(A2.2 AC13)*
- [x] **T15. Sign-up, login and reset pages, 2FA popup.** *(A2.2 AC8 to AC13)*
- [x] **T16. Account endpoints and preferences.** *(A2.2 AC14 to AC18)*
- [x] **T17. Account page.** *(A2.2 AC14 to AC18)*
- [x] **T18. Admin endpoints** for Admins and Users. *(A2.2 AC6, AC7)*
- [x] **T19. Callsign tokens**, including Admin revocation. *(A2.2 AC7, AC21 to AC23)*
- [ ] **T20. Final check.** Log check (A2.1 AC21), docs, statuses, every criterion has a test.

## Needs owner
- After push: confirm CI green (AC13 of A1), then make the CI check required on `main`; then set A1.1/A1.2 to done.
- Now possible: log in as the first Admin at <https://localhost/admin/login> with the two `NCM_FIRST_ADMIN_` values in `.env`, complete the setup, then remove both lines from `.env`.
- After that: you land on the External Service Keys page. Enter the real SMTP2Go API key (`api-` and 32 characters) and a sender address that is verified in your SMTP2Go account. T20's inbox checks need both.
- **Open: one real email with an attachment** (A1.3 was tested only against a mock server). The app can't send a test email, so a test that runs only when asked sends it. It uses the app's own email code, and a database of its own that is deleted afterwards. It doesn't read the keys from the keys page, so type them once more. With Docker running, in Git Bash in the repository folder:
  ```
  read -rsp "API key: " NCM_REAL_EMAIL_API_KEY; echo
  read -rp "Verified sender address: " NCM_REAL_EMAIL_SENDER
  read -rp "Your own address: " NCM_REAL_EMAIL_RECIPIENT
  export NCM_REAL_EMAIL_API_KEY NCM_REAL_EMAIL_SENDER NCM_REAL_EMAIL_RECIPIENT
  ./mvnw -pl backend test -Dtest=RealEmailTest
  unset NCM_REAL_EMAIL_API_KEY NCM_REAL_EMAIL_SENDER NCM_REAL_EMAIL_RECIPIENT
  ```
  Don't put these values in `.env` or another file. `BUILD SUCCESS` with `Skipped: 0` means SMTP2Go accepted the email. Then open the attachment `ncm-test.txt` in your inbox: it must read "This attachment arrived intact: é ✓ 73". If the test fails, its message gives SMTP2Go's reason.
- Before the first real sign-up: check in your SMTP2Go account that click tracking is off. Tracking replaces the links in emails with SMTP2Go's own, so SMTP2Go would see the links that give access to accounts, and they might not open the right page.
- **Question: should NCM limit how many sign-up emails one address can get?** Anyone can enter someone else's address on the sign-up page, again and again. nginx allows one internet address about 30 requests a minute, but someone using many internet addresses could fill a person's inbox. It would also cost SMTP2Go credits and hurt the sender's reputation. The spec has no limit per email address, so none is built.
  - Recommendation: at most 3 sign-up emails per address per hour, and the same for password resets (built in T14, also without a limit). Above that, the page gives its usual answer and sends nothing. The drawback: someone could use up a person's 3 emails, and that person then waits up to an hour, unless an earlier link still works.
  - The same question applies to 2FA codes by email (T13), but only someone who has the User's password can ask for those. Recommendation: include them, with a higher limit such as 10 an hour, so nobody is locked out of their account.
  - For password resets there is a second drawback without a limit: each new link cancels the old one (AC13), so someone who keeps asking can keep a person from using theirs.
  - This doesn't block the sprint. It should be decided before NCM goes public.
- **Question: should a User with an authenticator app also be able to choose email codes after a password reset?** The reset link and the email code both go to the same mailbox. So someone who can read a User's email can reset the password and pass the second step with an email code, even if the User also has an authenticator app. AC12 lets a User choose either method at each login, so it is built that way. Admins aren't affected, because they can't use email codes.
  - Recommendation: after a reset, a User who has an authenticator app must use it (or a recovery code) for the next login. This changes AC12 and needs your approval. A User with only email codes would see no change.
  - This doesn't block the sprint.

- **Question: should the limit of emails per address also cover email changes?** (T16) A logged-in User can ask to change to any address, so they can send emails to a stranger. nginx allows about 30 requests a minute, and each request also emails the User's own address. The limit you approved covers only sign-up, password reset and 2FA codes.
  - Recommendation: yes, at most 3 email change emails per new address per hour. Above that, the page gives its usual answer and sends nothing to the new address.
  - This doesn't block the sprint.

## Follow-ups
Carry this section and any open "Needs owner" items into the next sprint's TASKS.md; they are not recorded anywhere else.

- First feature that uses bulk sends: decide whether a batch stopped by an error must report what was already sent.
- A2.7: check a template's value names when an Admin saves it. A misspelled name is found only when an email is sent. This needs a list of each template's allowed values. Also turn `{{>name}}` (including another template) into a clear error: today it gives a 500, on saving a layout and on sending a template.
- A2.7: authorization on `EmailTemplateService` and `EmailLogService` when their admin endpoints are added.
- Production deployment: the Let's Encrypt private key must be readable by nginx, which runs as user 101.
- First feature that stores a location: add `hibernate-spatial`.
- `@hey-api/openapi-ts` update: remove the npm `overrides` block in `frontend/package.json` once it ships patched `cross-spawn`, `semver` and `js-yaml`. Dependabot won't update overrides.
- `@hey-api/openapi-ts` update: if it starts failing on a missing input file, remove the file check in `frontend/openapi-ts.config.ts` (R4).
- gitleaks update: the image version **and digest** are set by hand in `.githooks/pre-commit` and `.github/workflows/ci.yml`. Dependabot doesn't update them. Keep them identical.
- Node update: the version is set in three places: `frontend/pom.xml`, `.github/workflows/ci.yml` and `docker/frontend.Dockerfile`. Dependabot updates only the Dockerfile, so update the other two by hand in the same PR.
- Lombok update: check the jar's `flagUsage` keys for new annotations, and ban any that aren't on the ARCHITECTURE §4.7 allowed list in `backend/lombok.config` (R7).
- JDK update: the build prints JDK warnings from Lombok (`sun.misc.Unsafe`) and the Byte Buddy test agent. They're harmless on Java 25 but may break the build on a later JDK.
- Each review: check what ArchUnit can't. `@Setter` is used only on entities, and `@Builder` is never used on entities.
- Production deployment: nginx's port-80 server must serve `/.well-known/acme-challenge/` instead of redirecting it, or Let's Encrypt renewal fails.
- Production deployment: `docker-compose.prod.yml` was rehearsed locally with a self-signed certificate (2026-12-28). It has never run on the server with a real domain and certificate.
- Production deployment: check that nginx sees each visitor's real address, over IPv4 and IPv6. If Docker shows them all as one address, the login pause and the login limit apply to everyone together (A2.1 AC14).
- A2.5: issue callsign tokens with `StationTokenService.signIn` after checking who may use the callsign, and limit how often that endpoint can be called. Build the home page sign-in popup (`signin-popup.png`) and a sign-out button for stations, call `endAll` when a User claims a Station, and link tokens to Stations.
- A2.5: decide what a callsign sign-in does while a User or Admin is logged in in the same browser.
- A2.5: DOMAIN links a User to one Station, but spec A2.2 lists a Ham and a GMRS Station. Decide which.
- A2.7: pages for the Admin endpoints from T18 (Admins, Users, station tokens). Until then, Admins are invited through the API.
- A5: column order as a User preference.

## Blocked
- (none)
