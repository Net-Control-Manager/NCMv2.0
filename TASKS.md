# TASKS — Sprint A3.1_2027-01-01: Groups Backend

**Spec:** `docs/specs/M.A3/A3.1-groups-backend.md` (acceptance criteria in §4, owner decisions in §5, which win over §3)  **Plan:** `docs/specs/M.A3/A3-sprint-plan.md`  **Branch:** `sprint/A3.1_2027-01-01`
Do tasks in order. One task = one commit, prefixed with `A3.1:`. Done = `./mvnw verify` green, and also `npm run e2e` and `npm run e2e:setup` when the task changes pages.
No new dependency. No endpoints for Groups yet: they come with A3.2.
Unattended work on all sprints of the plan is approved by the owner (2026-12-31), including the review and its fixes. What isn't covered is built in the safest way or left out, and marked for the owner's review in PROGRESS.md.

- [x] **T0. Setup.** Branch, TASKS.md, ROADMAP, PROGRESS
- [ ] **T1.** Claim dialog text: `ClaimStationDialog` *(AC7)*
- [ ] **T2.** Lock the Station before its sign-ins in `StationRecordService.deactivate` and `activate`, with a test that runs both at once *(AC8)*
- [ ] **T3.** Types and bands with their default entries *(AC1, AC2)*
- [ ] **T4.** Group, managers, frequencies, logo table and `GroupAccessService` *(AC3 to AC5)*
- [ ] **T5.** Preambles, closings, roll calls, net templates *(AC3, AC4)*
- [ ] **T6.** POI tables and `util/validators/GeoJsonValidator` *(AC6)*
- [ ] **T7.** Final check: a test per criterion, screenshots, documents, statuses
- [ ] **T8.** Review of the whole sprint by a fresh agent, findings only, in `REVIEW.md`
- [ ] **T9.** Fixes by another fresh agent. A finding that contradicts the spec or an owner decision is rejected, with the reason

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
4. Decide whether NCM should learn about real email bounces (spec A2.7 §5). Today it knows only about emails that SMTP2Go refuses. Bounces need a new connection to SMTP2Go: NCM asks it regularly, or SMTP2Go calls a public NCM address.
5. Update `minimatch`, which only the build tools use and which never reaches visitors (approved on 2026-12-30, not done yet). `npm audit fix` would install 11.0.31 of 2026-12-29, and every version without the known faults is less than 7 days old. Recommended: run `npm audit fix` from 2027-01-05 on, and check that only `minimatch`, `@isaacs/nonrecursive-glob-match` and `brace-expansion` change in the lock file. A trial on a copy changed only these three, and `npm audit` then found nothing. Three moderate problems are known now, in `minimatch` up to 11.0.24 and in `@isaacs/nonrecursive-glob-match` up to 1.1.10: a harmful file pattern can make them very slow or use much memory.
6. Findings 3 and 9 of `REVIEW.md` (A2B.1): one sentence in ARCHITECTURE §9.2 about addresses of dialogs and sections, and whether the header's hand-built menu is accepted. The details are in PROGRESS.md, T12 of sprint A2B.1.
7. Look at the home page, `/nets/sample` and the admin portal in Night mode (A2B.1). No design exists for Night mode, so Claude chose the colors.
8. Read `docs/UI.md` (A2B.1). Every later agent follows it.
9. An address that doesn't exist says "This page could not be loaded. NCM may have been updated.", which is misleading (A2B.1). Recommended: a text of its own, such as "This page doesn't exist", with a link to the home page.
10. In the admin table of Stations at 1280 pixels, the three buttons of a row stand in three lines, because the new font is wider (A2B.1). Recommended: leave it, or make the side menu narrower later.
11. `/nets/sample` is open to everyone who knows the address, also on a public server, until M.A4 replaces it (A2B.1). It holds only made-up data.
12. The license texts of React, Leaflet, Radix and the other libraries are missing in the built pages (A2B.1). Recommended: add them to `/licenses.txt` before NCM goes public.
13. `/licenses.txt` is named only in the code of each page (A2B.1). Recommended: a small "Licenses" link at the bottom of the home page.
14. If the page of an emailed link can't be loaded, "Load again" then says "This link doesn't work", though the link still works from the email (A2B.1). Recommended: keep it, because the secret stays out of the browser's history, and give that page a clearer text later.
15. If someone opens a second emailed link in the same tab while "could not be loaded" is shown, its secret stays in that tab's history (A2B.1). Recommended: leave it, because it is rare and the secret stays in that browser.

## Postponed fixes
Postponed by the owner on 2026-12-28, and again on 2026-12-29. **Don't start these until the owner says so.** Fix 1 and 2 are needed before NCM goes public.
1. **Login pause and IPv6 (A2.1 AC14).** The pause counts wrong passwords per internet address. With IPv6, one home connection usually has a huge number of addresses, so someone can change address after every 5 guesses and avoid the pause. nginx's login limit has the same gap. Recommended fix: count all IPv6 addresses of one connection (the first 64 bits) as one, in the pause and in nginx. People on the same connection then share a pause for the same account, as they already do with IPv4. Nothing changes for IPv4. This changes a business rule, so the owner confirms it first and it goes into spec A2.1.
2. **Login at the moment of a password change.** A login with the old password that is being checked at the very moment of a password change or reset can still start a session. It matters only for accounts without 2FA, and the time for it is a fraction of a second. Recommended fix: a number in the account that goes up with each new password and is compared with the session.
3. **Callsign in the record of Admin actions (A2.2 AC26).** When an Admin revokes a station token, the record holds only the token's ID, and the token itself is deleted. So nobody can see later which callsign it had. Recommended fix: store the callsign in the record. Callsigns are public in the FCC database, but AC26, the spec and the rule in ARCHITECTURE §8 say the record holds no personal data, so the owner first confirms that a callsign is allowed there. Records made before the fix can't be completed.

## Follow-ups
Carry this section, "Postponed fixes" and any open "Needs owner" items into the next sprint's TASKS.md; they are not recorded anywhere else.

- Early in the next sprint with backend work (owner, 2026-12-31: not in A2B.1): claim a Station with a real FCC license. The owner tried on 2026-12-31 and could not find the accepted form of the address. NCM compares only the street line of the license, so a city, state or ZIP makes the claim fail, and so does "Street" where the FCC has "St". The dialog doesn't say this. Decide with the owner: a clearer text and an example in the dialog, or a more tolerant comparison (spec A2.5 AC2).
- Early in the next sprint with backend work (owner, 2026-12-31: not in A2B.1): a claim locks the Station and then deletes its sign-ins, but the weekly update deletes the sign-ins of an ended Station before it writes the Station. On the same Station at the same moment, PostgreSQL may end one of them with an error. Only read in the code. Fix: lock the Station first in `StationRecordService.deactivate` and `activate` too, and test both at once.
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
