# TASKS — Sprint A2.3-A2.4_2026-12-28: FCC Licenses, Stations and Geocoding

**Specs:** `docs/specs/M.A2/A2.3-fcc-license-data-import.md`, `docs/specs/M.A2/A2.4-fcc-station-sync.md` (acceptance criteria in §4 and owner decisions in §5 of each)  **Branch:** `sprint/A2.3-A2.4_2026-12-28`
Do tasks in order. One task = one commit, prefixed `A2.3:` or `A2.4:`. Done = `./mvnw verify` green, and also `npm run e2e` and `npm run e2e:setup` when the task changes pages or the API (T4 to T6).
Criteria belong to the feature named in the step's heading.
"Prove" = break the guardrail on purpose, confirm the failure, remove the breakage, record it in PROGRESS.md. Never commit the breakage. To prove: the exchange without its transaction, the 10% limit, the import lock, a logged TomTom address.
No test contacts the FCC, TomTom or what3words.
Nothing from this sprint is deployed until both features are done.
Unattended work until the sprint is complete is approved by the owner (2026-12-28), within CLAUDE.md. A new dependency is allowed only if a specification can't be met without it, and it is well-vetted for security and follows industry best practice. The default is to add none. Record each one, with the reason, in PROGRESS.md.

- [x] **T0. Sprint setup.** Branch, specs, TASKS.md, approved document changes, ROADMAP status, PROGRESS entry.

**Step 1: FCC licenses (A2.3)**
- [x] **T1. Callsign validator** and the build rule. *(AC1, AC2)*
- [x] **T2. License tables and file reading.** *(AC5, AC7, AC8)* First check the field positions against the FCC's PDF.
- [x] **T3. Import with backup.** *(AC4 to AC6, AC9, AC10, AC14)*
- [x] **T4. Weekly task, startup import, Admin endpoint.** *(AC3, AC11 to AC13)* Includes the email to Admins about a failed import *(AC15)*. Then one real import on the local stack.

**Step 2: Keys and validators (A2.4)**
- [x] **T5. TomTom and what3words keys** in backend and page. *(AC1)*
- [x] **T6. Grid square, what3words and phone validators**, and the phone rule for accounts. *(AC2 to AC4)*

**Step 3: Geocoding (A2.4)**
- [x] **T7. Grid square calculation.** *(AC7, AC8)*
- [x] **T8. TomTom client.** *(AC11, AC12)*
- [x] **T9. what3words client and full conversion.** *(AC7, AC10, AC12)*
- [x] **T10. Location Router**, with cross streets. *(AC9)*

**Step 4: Stations (A2.4)**
- [x] **T11. Station table and User links** (`hibernate-spatial` was added in T7). *(AC5, AC6)*
- [x] **T12. New Station import.** *(AC13 to AC16)*
- [x] **T13. Weekly Station update.** *(AC17 to AC21)*
- [x] **T14. Emails to Admins about locations.** *(AC22, AC23)*
- [x] **T15. Final check.** Every criterion has a test, log check, docs, statuses, and an opt-in `RealGeocodingTest` like `RealEmailTest`.
- [x] **T16. Review** of the whole sprint by a fresh agent, which writes findings to `REVIEW.md` and changes no code.
- [x] **T17. Review fixes** by another fresh agent. A finding that contradicts a spec, an owner decision or a known fact is not followed; it is recorded as rejected, with the reason. Changes to business rules wait for the owner.

## Needs owner
1. Get the special terms from TomTom and what3words in writing before entering real keys: with a key set, NCM stores their results. Ask for: permanent storage, showing what3words addresses next to coordinates, and storing coordinates that came from a what3words address.
2. Run `RealGeocodingTest` with both keys. It asks TomTom and what3words about public places only, and sends no email. It stores nothing outside its own database, which is deleted afterwards. Docker must be running. In PowerShell, from the repository root:
   ```powershell
   $env:NCM_REAL_TOMTOM_KEY = Read-Host "TomTom key"
   $env:NCM_REAL_WHAT3WORDS_KEY = Read-Host "what3words key"
   .\mvnw.cmd -pl backend test "-Dtest=RealGeocodingTest"
   Remove-Item Env:NCM_REAL_TOMTOM_KEY, Env:NCM_REAL_WHAT3WORDS_KEY
   ```
   The keys are typed at the prompts, so they aren't in a file or in the command history. In what it prints, check:
   - Each place is where it should be on a map. The test itself accepts a difference of about 10 km.
   - Right addresses have a score of at least 0.8, also the ones in Puerto Rico and with a `/`. "99999 Nowhere Rd" should be missing or have a lower score. If not, the limit in `TomTomClient` (spec A2.4 AC11) must change.
   - "Douglas & Tudor, Lee's Summit" is found as a crossing.
   - A what3words error may mean that your plan doesn't include converting words to coordinates.
3. Remove the two `NCM_FIRST_ADMIN_` lines from `.env` if the setup is complete.
4. Push, and check that CI is green.
5. Confirm how the weekly update treats a lookup that finds only a part of a location (spec A2.4 §6, T13). The criteria say only what happens if geocoding "fails". Built like this:
   - **Changed address:** the change is aborted if no coordinates are found, or if a part that the Station already has (county, what3words address, grid square) would become empty.
   - **New Station:** it keeps whatever was found.
   - **Cross street:** a missing one never counts, because a Station has no such field.
   - **No location yet:** this also means a Station without a what3words address. It is looked up again every week, but not if the license has only a PO box.
   - **Emails:** they list aborted changes and Stations without coordinates, not a missing what3words address alone.
6. Confirm what happens if the FCC gives the same license (same FCC ID) a new callsign. The spec describes only a new holder. Built: the Station gets the new callsign, and everyone signed in with the old one is signed out.
7. Decide whether NCM catches up on a missed weekly run (review finding 4). If the server is off or restarts on Monday around 01:00 Central, the week is lost: ended licenses keep an active Station and their callsign tokens until the next Monday, and nobody is told. Until you decide, an Admin can start a run with `POST /api/v1/admin/fcc-license-imports`.
   - **A (recommended):** NCM remembers when the last whole run ended. When it starts, it runs at once if one was missed.
   - **B:** NCM only emails the Admins that a run was missed.
   - **C:** nothing changes.
8. Decide about weekly lookups while the what3words key is missing. Every Station with a street address then has no what3words address, so it is looked up again each week, with up to two TomTom requests per Station. Nothing changes if you enter both keys together.
   - **A (recommended):** no repeated lookup while the what3words key is missing, if the Station already has coordinates.
   - **B:** leave it, and always enter both keys.
9. Decide about a new address without a county. If a Station has a county and TomTom gives none for its new address, the change is aborted every week and the Station stays in the weekly email. First check with `RealGeocodingTest` (2) whether TomTom gives a county in Puerto Rico; other territories need a separate check.
   - **A (recommended):** accept an empty county for a new address if its coordinates were found. A county that belongs to the old address would be wrong anyway. This changes the rule in 5.
   - **B:** keep aborting the change.
10. Decide whether NCM reports an old FCC file. A file that isn't newer is skipped, and only the log says so. If the FCC stops publishing, or once gives a file a date far in the future, the licenses silently become outdated.
    - **A (recommended):** an email to the Admins when the last imported file is more than three weeks old.
    - **B:** leave it.
11. Check this computer. Java itself crashed five times in builds (once on 2026-12-28, four times on 2026-12-29 from 02:11 to 02:25), each time at a different place inside its own compiler, not in NCM's code. Repeating the command worked in the end. The cause isn't known: run the Windows Memory Diagnostic, and update the JDK. The reports `hs_err_pid*.log` are in the repository folder and ignored by Git.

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
- A2.7: pages for the Admin endpoints from T18 (Admins, Users, station tokens). Until then, Admins are invited through the API.
- A2.7, **before NCM goes public** (owner's decision, 2026-12-28): an Admin can turn off the authenticator app of a User who lost both the app and the recovery codes. The Admin first checks who the User is and needs a 2FA code from the last 10 minutes. The User's sessions end, the User is told by email, and the action is recorded with the Admin who did it.
- A2.7: a page for the record of Admin actions (A2.2 AC26). It joins two tables: `admin_action` in `ncm`, and `external_service_key_change` in `ncm_config`. Until then they can only be read in the database.
- A2.7: changes to email templates and the email layout must be recorded too. No endpoint calls them yet. `AdminActionRecordTest` fails if a new endpoint for Admins records nothing.
- A5: column order as a User preference.
- A2.5: `StationImportService.importStation` creates or finds the Station of a callsign, and doesn't check who asks. It can take several seconds, because it looks up the address, and must not run in a transaction. Limit how often its endpoint can be called: each new Station uses TomTom and what3words requests.
- When there are thousands of Stations: measure how long the weekly update takes, above all if TomTom doesn't answer (up to 10 seconds per request, one Station after the other). No import can start meanwhile.
- A2.5: temporary Stations get their own table, tied to the session token (owner, 2026-12-28). Decide what a net or timeline entry refers to after one is erased, because timeline entries are never changed or deleted.
- A2.5: decide whether a User's link to a deactivated Station ends too. (Its callsign tokens are revoked in this sprint.) The link can't give access to the new holder's Station, because it points to the FCC ID.
- A2.5: custom callsigns for unlicensed Stations. Decide whether one may look like an FCC callsign.
- A2.7: a page to start an import and see its result, and a way to solve Stations whose location can't be found.
- A5: when someone types a location on a net page, the browser needs a backend address (endpoint) to send it to. Decide who may use it and how often, because one conversion uses up to three TomTom requests and one what3words request. Build it with the toast for a failed conversion.
- A5.6: when a Station without a valid location is added to a net, the Net Operators get a warning toast. `importStation` already tells the caller.

## Blocked
- (none)
