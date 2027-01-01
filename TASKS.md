# TASKS — Sprint A2.5-A2.7_2026-12-29: Station Claim, Station Management and Admin Portal

**Specs:** `docs/specs/M.A2/A2.5-user-station-claim.md`, `A2.6-user-station-management.md`, `A2.7-admin-portal.md` (acceptance criteria in §4 and owner decisions in §5 of each)  **Branch:** `sprint/A2.5-A2.7_2026-12-29`
Do tasks in order. One task = one commit, prefixed with its feature (`A2.5:`, `A2.6:`, `A2.7:`; T1 with `A2.4:`). Done = `./mvnw verify` green, and also `npm run e2e` and `npm run e2e:setup` when the task changes pages or the API.
Criteria belong to the feature named in the step's heading, unless the task names another.
No test or development stack contacts the FCC, TomTom, what3words or OpenStreetMap, or sends a real email.
Unattended work until the sprint is complete, including the review and its fixes, is approved by the owner (2026-12-29), within CLAUDE.md. Approved new dependencies: `@tanstack/react-table` 9.x (exact version, at least 7 days old, no open advisory), `leaflet`, `@types/leaflet`, `@radix-ui/react-popover`. No others. (`react-leaflet` was approved too, and removed on 2026-12-30.)

"Prove" (break it on purpose, see the test fail, restore): address check of a claim, end of sign-ins on a claim, 7-day end, unique temporary callsign, owner protection, impersonation limits and its record, a personal value in the system log, a script in an email preview.
Never commit the breakage. Record each proof in PROGRESS.md.

- [x] **T0. Setup.** Branch, criteria and decisions in the specs, TASKS.md, approved documents, ROADMAP, PROGRESS

**Step 1: Carried-over fixes**
- [x] **T1.** Lookups without a what3words key, missing county, old FCC file *(A2.3 AC16; A2.4 AC17, AC20)*

**Step 2: Station claim (A2.5)**
- [x] **T2.** Tokens linked to Stations, temporary Stations *(AC18 to AC20)*
- [x] **T3.** Current Station, one identity per browser *(AC9, AC11, AC12)*
- [x] **T4.** Sign-in endpoints and limits *(AC14 to AC16)*
- [x] **T5.** Claim, release, switch: backend *(AC1 to AC8, AC10)*
- [x] **T6.** Sign-in popup, header, sign-out *(AC13, AC17)*
- [x] **T7.** Stations on the account page *(AC1, AC5, AC7, AC8, AC10)*

**Step 3: Station management (A2.6)**
- [x] **T8.** Replaced Stations *(AC1 to AC4)*
- [x] **T9.** Editing one's Stations *(AC5 to AC8)*

**Step 4: Portal base (A2.7)**
- [x] **T10.** Portal frame, menu, keys page moved *(AC1, AC29)*
- [x] **T11.** Shared table, decision 0004 *(AC2)*
- [x] **T12.** Owners, Admin Users page, wider record of Admin actions *(AC3, AC28)*

**Step 5: Logs and errors**
- [x] **T13.** System log and its page, with live refresh *(AC20, AC21, AC24)*
- [x] **T14.** Errors, their page, notifications *(AC21 to AC24)*
- [x] **T15.** Admin Actions page *(AC24)*

**Step 6: Emails**
- [x] **T16.** Template rules and endpoints *(AC25, AC26)*
- [x] **T17.** Safe email frame, editor page, email log page *(AC24, AC25, AC27)*

**Step 7: Users and Stations**
- [x] **T18.** Users page and actions *(AC4 to AC8)*
- [x] **T19.** Impersonation *(AC9 to AC13)*
- [x] **T20.** Stations page, sign-ins, location actions *(AC14 to AC16, AC18)*
- [x] **T21.** Location dialog with map *(AC17)*
- [x] **T22.** Dashboard *(AC19)*

**Step 8: Finish**
- [x] **T23.** Final check: a test per criterion, log check, documents, statuses
- [x] **T24.** Review of the whole sprint by a fresh agent, findings only, in `REVIEW.md`
- [x] **T25.** Fixes by another fresh agent. A finding that contradicts a spec or your decision is rejected, with the reason
- [x] **T26. Report** for the owner as a PDF: what happened in the sprint, and the next steps.

## How it is built
Approved with the plan (owner, 2026-12-29).

**Station sign-in and identity**
- `StationTokenService`, `StationCookie`: a token now points to a Station or a temporary Station instead of a callsign text. No public endpoint has issued a token yet, so the migration may empty that table.
- `StationImportService.importStation` stays the only way to create a licensed Station. Claims check the address before calling it, so a wrong guess costs no lookup.
- New `CurrentStationService` (AC9), used by `SessionService`. Attempt limit: reuse the pattern of `LoginPauseService`.

**Database:** new migrations from V23 on.
- `station`: FRN, own name columns beside the FCC's, `replaced_by_station_id`
- `temporary_station`, `system_log`, `system_error`
- `admin_account.is_owner`. Migration: the recorded first Admin, or the only active Admin. This install has one Admin, so that is you
- `admin_action.subject_id` becomes text, because Stations and templates have no UUID
- `email_template`: sample values, used for the preview and the check on saving

**Impersonation:** built on Spring Security's switch-user authority, inside `AccountSessions` and `AccessRules`. `user()` accepts it; `userWithRecentLogin()` and the confirmation of an email change never do. Each request also checks that the Admin still exists, because removing an Admin ends only sessions under the Admin's own name.

**Frontend:** `AdminLayout` beside `AppLayout`, shared table in `components/`, one feature folder per page. Reuse `Dialog`, `Panel`, `Form`, `useSensitiveAction`, `RecentLoginDialog`.

**Security headers (nginx)**
- Email preview: a frame in the page would inherit NCM's rules and lose the email's styling, so it gets its own sandboxed document with stricter rules. T17 proves this in a real browser before building the editor.
- Map: only OpenStreetMap's image address is added to the allowed sources. Map images send only NCM's domain as referrer, which OpenStreetMap requires.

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
4. ~~Push, and check that CI is green.~~ Done on 2026-12-31.
5. Decide whether NCM should learn about real email bounces (spec A2.7 §5). Today it knows only about emails that SMTP2Go refuses. Bounces need a new connection to SMTP2Go: NCM asks it regularly, or SMTP2Go calls a public NCM address.
6. Update `minimatch`, which only the build tools use and which never reaches visitors (approved on 2026-12-30, not done yet). `npm audit fix` would install 11.0.31 of 2026-12-29, and every version without the known faults is less than 7 days old. Recommended: run `npm audit fix` from 2027-01-05 on, and check that only `minimatch`, `@isaacs/nonrecursive-glob-match` and `brace-expansion` change in the lock file. A trial on a copy changed only these three, and `npm audit` then found nothing. Three moderate problems are known now, in `minimatch` up to 11.0.24 and in `@isaacs/nonrecursive-glob-match` up to 1.1.10: a harmful file pattern can make them very slow or use much memory.

## Found by the final check, for the review (T24)
1. An email address could reach the backend's own log. Fixed in T25 (`5c19cd4`), see finding 2 in `REVIEW.md`.

## Postponed fixes
Postponed by the owner on 2026-12-28, and again on 2026-12-29. **Don't start these until the owner says so.** Fix 1 and 2 are needed before NCM goes public.
1. **Login pause and IPv6 (A2.1 AC14).** The pause counts wrong passwords per internet address. With IPv6, one home connection usually has a huge number of addresses, so someone can change address after every 5 guesses and avoid the pause. nginx's login limit has the same gap. Recommended fix: count all IPv6 addresses of one connection (the first 64 bits) as one, in the pause and in nginx. People on the same connection then share a pause for the same account, as they already do with IPv4. Nothing changes for IPv4. This changes a business rule, so the owner confirms it first and it goes into spec A2.1.
2. **Login at the moment of a password change.** A login with the old password that is being checked at the very moment of a password change or reset can still start a session. It matters only for accounts without 2FA, and the time for it is a fraction of a second. Recommended fix: a number in the account that goes up with each new password and is compared with the session.
3. **Callsign in the record of Admin actions (A2.2 AC26).** When an Admin revokes a station token, the record holds only the token's ID, and the token itself is deleted. So nobody can see later which callsign it had. Recommended fix: store the callsign in the record. Callsigns are public in the FCC database, but AC26, the spec and the rule in ARCHITECTURE §8 say the record holds no personal data, so the owner first confirms that a callsign is allowed there. Records made before the fix can't be completed.

## Follow-ups
Carry this section, "Postponed fixes" and any open "Needs owner" items into the next sprint's TASKS.md; they are not recorded anywhere else.

- Early in the next sprint: claim a Station with a real FCC license. The owner tried on 2026-12-31 and could not find the accepted form of the address. NCM compares only the street line of the license, so a city, state or ZIP makes the claim fail, and so does "Street" where the FCC has "St". The dialog doesn't say this. Decide with the owner: a clearer text and an example in the dialog, or a more tolerant comparison (spec A2.5 AC2).
- Early in the next sprint: a claim locks the Station and then deletes its sign-ins, but the weekly update deletes the sign-ins of an ended Station before it writes the Station. On the same Station at the same moment, PostgreSQL may end one of them with an error. Only read in the code. Fix: lock the Station first in `StationRecordService.deactivate` and `activate` too, and test both at once.
- During each sprint: run `./mvnw verify` on Linux too, not only at the end. A test that failed only there made CI red (2026-12-30). Also run the backend tests in a few random orders, because GitHub's order differs (2026-12-31): `./mvnw -pl backend test -Dsurefire.runOrder=random -Dsurefire.runOrder.random.seed=<number>`.
- First feature that uses bulk sends: decide whether a batch stopped by an error must report what was already sent.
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
- A5: column order as a User preference.
- When there are thousands of Stations: measure how long the weekly update takes, above all if TomTom doesn't answer (up to 10 seconds per request, one Station after the other). No import can start meanwhile.
- A5: when someone types a location on a net page, the browser needs a backend address (endpoint) to send it to. Decide who may use it and how often, because one conversion uses up to three TomTom requests and one what3words request. Build it with the toast for a failed conversion.
- A5.6: when a Station without a valid location is added to a net, the Net Operators get a warning toast. `importStation` already tells the caller.
- Around milestone C: permanent non-ham Stations that an Admin sets up and links to a User (spec A2.5 §3.4).
- Before the first production migration: decide the limit of 1,000 new Stations with an address lookup in 24 hours (A2.5 AC16), because many Stations may be created at once then.
- A4: net history follows the link from a replaced Station to the one that replaced it (A2.6 AC2).
- A4: net numbers on the admin dashboard.
- M.A3: "Groups" needs its page in the admin portal; the menu already shows it.

## Blocked
- (none)
