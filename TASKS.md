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
- [x] **T19a. Authenticator app after a password reset.** The next login needs the app or a recovery code. *(A2.2 AC24, changes AC12)*
- [x] **T19b. Limit of emails per address**, for sign-up, password reset, 2FA codes and email changes. *(A2.2 AC25)*
- [x] **T19c. Record of Admin actions**, with the Admin who did it. *(A2.2 AC26)*
- [x] **T20. Final check.** Log check (A2.1 AC21), docs, statuses, every criterion has a test. The checks in a real inbox are **still open**: see "Needs owner". No automated test covers them, nor Safari, Firefox, a real phone or a screen reader (part of A2.1 AC22).

## Needs owner
In this order. Steps 1 to 6 finish A2.1 and A2.2.

1. **Save two keys.** Copy `NCM_CONFIG_ENCRYPTION_KEY` and `NCM_TOTP_ENCRYPTION_KEY` from `.env` to your password manager. Without them, the stored External Service Keys can't be read and nobody can log in with an authenticator app.
2. **Complete the first Admin's setup.** Log in at <https://localhost/admin/login> with the two `NCM_FIRST_ADMIN_` values in `.env`, and save the recovery codes. Then remove both lines from `.env`.
3. **Prepare SMTP2Go.** In your SMTP2Go account, verify a sender address and check that click tracking is off. Tracking replaces the links in emails, so SMTP2Go would see links that give access to accounts, and they might not open the right page. Then enter the API key and the sender address on the External Service Keys page, where you land after step 2.
4. **Send one real email with an attachment.** NCM has no button for this, so a test sends it. It doesn't read the keys page, so type the values once more. With Docker running, in Git Bash in the repository folder:
   ```
   read -rsp "API key: " NCM_REAL_EMAIL_API_KEY; echo
   read -rp "Verified sender address: " NCM_REAL_EMAIL_SENDER
   read -rp "Your own address: " NCM_REAL_EMAIL_RECIPIENT
   export NCM_REAL_EMAIL_API_KEY NCM_REAL_EMAIL_SENDER NCM_REAL_EMAIL_RECIPIENT
   ./mvnw -pl backend test -Dtest=RealEmailTest
   unset NCM_REAL_EMAIL_API_KEY NCM_REAL_EMAIL_SENDER NCM_REAL_EMAIL_RECIPIENT
   ```
   Don't put these values in `.env` or another file. `BUILD SUCCESS` with `Skipped: 0` means that SMTP2Go accepted the email. Then open the attachment `ncm-test.txt` in your inbox: it must read "This attachment arrived intact: é ✓ 73". If the test fails, its message gives SMTP2Go's reason.
5. **Check the account emails in a real inbox.** Use two extra addresses that you can read, called A and B here (for example `name+a@…` and `name+b@…`). Address B can't sign up again after the last check. Open the links on this computer, because they lead to `localhost`.
   - Sign-up: enter A at <https://localhost/signup>, open the link and choose a password.
   - Email code: choose "Get codes by email" in the popup and enter the code. Log out, log in and use a new code.
   - Password reset: log out, use "Forgot your password?" on the login page, open the link and choose a password. Log in again.
   - Email change: on "Your account", change the address to B. A gets a notice, and B gets the link. Confirm it.
   - Deletion: delete the account. B gets a notice.
   - Admin password reset: use "Forgot your password?" at <https://localhost/admin/login>. The next Admin login still needs your authenticator app.
   - Each email must arrive, look right and not be in the spam folder. Then check the email log. Every link and code must read `[hidden]`:
     ```
     docker compose exec postgres psql -U postgres ncm -c "SELECT template_key, status, text_body FROM ncm.email_log ORDER BY created_at DESC LIMIT 15"
     ```
6. **Push, and check that CI is green.** Then make the CI check required on `main`, and set A1.1 and A1.2 to done in ROADMAP (AC13 of A1). If steps 4 and 5 went well too, set A2.1 and A2.2 to done.
7. **Look at the design and the texts** of the new pages and emails (spec A2.2 §3.2). Every colour, size and space is in `tokens.css`.

## Postponed fixes
Postponed by the owner on 2026-12-28. **Don't start these until the owner says so.** Fix 1 and 2 are needed before NCM goes public.
1. **Login pause and IPv6 (A2.1 AC14).** The pause counts wrong passwords per internet address. With IPv6, one home connection usually has a huge number of addresses, so someone can change address after every 5 guesses and avoid the pause. nginx's login limit has the same gap. Recommended fix: count all IPv6 addresses of one connection (the first 64 bits) as one, in the pause and in nginx. People on the same connection then share a pause for the same account, as they already do with IPv4. Nothing changes for IPv4. This changes a business rule, so the owner confirms it first and it goes into spec A2.1.
2. **Login at the moment of a password change.** A login with the old password that is being checked at the very moment of a password change or reset can still start a session. It matters only for accounts without 2FA, and the time for it is a fraction of a second. Recommended fix: a number in the account that goes up with each new password and is compared with the session.
3. **Callsign in the record of Admin actions (A2.2 AC26).** When an Admin revokes a station token, the record holds only the token's ID, and the token itself is deleted. So nobody can see later which callsign it had. Recommended fix: store the callsign in the record. Callsigns are public in the FCC database, but AC26, the spec and the rule in ARCHITECTURE §8 say the record holds no personal data, so the owner first confirms that a callsign is allowed there. Records made before the fix can't be completed.

## Follow-ups
Carry this section, "Postponed fixes" and any open "Needs owner" items into the next sprint's TASKS.md; they are not recorded anywhere else.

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
- A2.5: spec A2.2 §3.4 erases a temporary Station when its token ends, but in DOMAIN each timeline entry names its Station and is never changed or deleted. Decide what happens to a temporary Station that has been in a net.
- A2.7: pages for the Admin endpoints from T18 (Admins, Users, station tokens). Until then, Admins are invited through the API.
- A2.7, **before NCM goes public** (owner's decision, 2026-12-28): an Admin can turn off the authenticator app of a User who lost both the app and the recovery codes. The Admin first checks who the User is and needs a 2FA code from the last 10 minutes. The User's sessions end, the User is told by email, and the action is recorded with the Admin who did it.
- A2.7: a page for the record of Admin actions (A2.2 AC26). It joins two tables: `admin_action` in `ncm`, and `external_service_key_change` in `ncm_config`. Until then they can only be read in the database.
- A2.7: changes to email templates and the email layout must be recorded too. No endpoint calls them yet. `AdminActionRecordTest` fails if a new endpoint for Admins records nothing.
- A5: column order as a User preference.

## Blocked
- (none)
