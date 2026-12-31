# Review: sprint/A2.5-A2.7_2026-12-29 (Station claims, Station management, admin portal)

**Reviewed:** 2026-12-30, `git diff 88c79e4...HEAD` up to `cf16149`, without `frontend/src/api` and lock files
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/DOMAIN.md`, `docs/decisions/`, specs A2.1 to A2.7
**Main question:** did the agents that built this claim untrue things, or write tests that prove nothing?

## Verdict

No sign of invented work. The code does what `PROGRESS.md` and the specs say, with two inaccurate sentences (findings 3 and 5). 22 rules were broken on purpose in a copy, and the tests noticed every one. Five things are left to fix, none serious; two of them (1 and 2) concern personal data. The review also has gaps: see the end.

## Findings

### 1. Medium: details saved while a Station is being released can stay on it
- **Where:** `backend/src/main/java/com/ncm/app/service/station/StationDetailsService.java:38-49` and `ClaimRecordService.java:159-164`
- **What is wrong:** saving details checks who owns the Station without locking it, and relies on the Station's version to notice changes. A release erases the details. If there were none yet, erasing changes nothing, so the version stays the same and the save isn't refused.
- **Rule:** A2.5 AC7 (a release erases the contact details), A2.6 AC8.
- **How it shows:** a User saves their first contact details in one tab while the Station is released at the same moment (by them, by an Admin, or by deleting the account). Their email address, phone number and names stay on a Station that nobody has. The next person who claims it sees them. This needs two requests within moments of each other, so it is rare.
- **Evidence:** seen in a run, with a temporary test in a copy that forced this order. Without earlier details, the save succeeded and `private@example.com` stayed on the Station while no account had it. With earlier details, the save was refused as it should be.
- **Certainty:** certain that the code allows it. Not reproduced with two real requests. That the next User sees the details is read in the code (`linkStation` erases nothing).
- **Suggested fix:** lock the Station (`stationRepository.lockStation`) in both places, and check the ownership after getting the lock. Add a test for a Station without earlier details.
- **Outcome:** fixed in `feadbc1`. Saving details and every kind of release lock the Station first and check the owner afterwards. Several Stations are locked oldest first. `StationReleaseIntegrationTest` sends the two requests at the same time, in both orders, for a release by the User, by an Admin and by deleting the account. With the old code the address stayed on the Station in all three cases.

### 2. Medium, already known: an email address can reach the backend's own log
- **Where:** `TASKS.md:99`, "Found by the final check"
- **What is wrong:** when two requests save the same address at once, the database refuses the second, and Hibernate logs the refusal with the address.
- **Rule:** `CLAUDE.md` (never log emails), ARCHITECTURE §8.
- **How it shows:** nobody sees it in the app. The address is in the log on the server.
- **Evidence and certainty:** taken from `TASKS.md`; I didn't reproduce it.
- **Suggested fix:** the one in `TASKS.md` (`logServerErrorDetail=false` for both databases). `AC21_theAddressInAnErrorOfTheDatabaseIsNotStored` needs the address in the error, so that test must change with it, and must still prove its rule.
- **Outcome:** fixed in `5c19cd4` for the app's two databases and the migrations, in the code instead of `.env`. `DatabaseErrorIntegrationTest` reproduced the fault with two transactions at the same moment, and also covers empty and forbidden values, batches and every connection. The changed AC21 test requires that the address is absent, and proves its own rule with an error that has the address in its message.

### 3. Minor: the build test for recent 2FA codes checks less than the spec says
- **Where:** `backend/src/test/java/com/ncm/AdminActionRecordTest.java:115-127`; claim in `docs/specs/M.A2/A2.7-admin-portal.md:206`
- **What is wrong:** the spec says the test fails for a change that needs no recent code, unless it is on a list. It only looks for the rule `@accessRules.admin()`. An endpoint with another rule, such as `adminInSetup()`, passes without being on the list.
- **How it shows:** not at all today. The two methods of `AdminSetupService` that use `adminInSetup()` can't ask for a code, because that Admin has no authenticator app yet. A future endpoint could slip through.
- **Evidence and certainty:** read in the code; certain.
- **Suggested fix:** let the test require `adminWithRecentCode()` or an entry on the list, and add the setup endpoints with their reason.
- **Outcome:** fixed in `5ff64df`. The stricter test also found `ImpersonationController.stopImpersonation`, which is on the list now, because ending an impersonation only gives up rights.

### 4. Minor: a non-ham callsign can consist only of hyphens
- **Where:** `backend/src/main/java/com/ncm/app/util/validators/TemporaryCallsignValidator.java:13`
- **What is wrong:** `---` is accepted. Owner decision 4 of A2.5 allows "letters, digits and hyphens", so this follows the words, but probably not the intention.
- **How it shows:** a visitor can appear as `---` in lists.
- **Evidence and certainty:** seen in a run (the validator answers "valid"); certain.
- **Suggested fix:** the owner decides whether at least one letter or digit is required.
- **Outcome:** the owner decided on 2026-12-30 that it is required. Done in `044ef69`: A2.5 decision 4 and AC18, the check, its message and the explanation in the popup.

### 5. Minor: one sentence in the spec is wrong
- **Where:** `docs/specs/M.A2/A2.6-user-station-management.md:68`
- **What is wrong:** it says that a release between opening and saving the details gives 409. The code gives 404, because it checks the ownership first (`StationDetailsService.java:39`).
- **How it shows:** the User reads "You have no such Station", which is a good answer. Only the document is wrong.
- **Evidence and certainty:** read in the code; certain.
- **Suggested fix:** correct the sentence together with finding 1.
- **Outcome:** corrected in `b4e3245`. A move to a new Station gives 404 too.

### 6. Minor, already known: `npm audit` reports `minimatch`
- **Where:** `TASKS.md:96`, "Needs owner" 6. Versions 11.0.0 to 11.0.24, GHSA-p9q2-3w37-w9wr, rated moderate.
- **How it shows:** not at all for visitors: only the build tools use it.
- **Suggested fix:** the one in `TASKS.md`, after the owner's approval.
- **Outcome:** open. The owner approved it, but every version without the fault is less than 7 days old: 11.0.25 is from 2026-12-25, and `npm audit fix` would install 11.0.31 from 2026-12-29. Nothing was changed. See "Needs owner" 6 in `TASKS.md`.

## Do the tests fail when a rule is broken?

I broke these rules in a copy. Before that, the chosen tests passed there. The rules of each table were broken together, and I matched each failed test to its rule. The last frontend rule was only noticed by `ListTable.test.tsx`, in a second run of all frontend tests with just that rule broken.

| Backend rule that was removed | Criterion | Noticed |
|---|---|---|
| Version check when saving Station details | A2.6 AC8 | yes |
| A claim ends the sign-ins with the callsign | A2.5 AC6 | yes |
| A release erases the details | A2.5 AC7, A2.7 AC8 | yes |
| Parts of a non-ham callsign must not look like an FCC callsign | A2.5 AC18 | yes |
| Notice after 21 days (changed to 19) | A2.3 AC16 | yes |
| A location never loses a part | A2.4 AC20 | yes |
| Impersonation ends after 30 minutes | A2.7 AC10 | yes |
| A phone number changed by an impersonating Admin is recorded | A2.7 AC12 | yes, twice |
| Deleted Users aren't counted | A2.7 AC19 | yes |
| A solved error reopens | A2.7 AC22 | yes |
| Paging of the Admin Actions from two databases | A2.7 AC24 | yes |
| Nobody removes an owner | A2.7 AC28 | yes |
| Nobody else changes an owner | A2.7 AC28 | yes |

| Frontend rule that was removed | Criterion | Noticed |
|---|---|---|
| Log pages refresh every 10 seconds | A2.7 AC24 | yes |
| The bell never refreshes by a timer | A2.7 AC23 | yes |
| The page is left when impersonation ends | A2.7 AC10 | yes |
| The site opens after starting impersonation | A2.7 AC9 | yes |
| The Admin confirms that they checked who the User is | A2.7 AC7 | yes |
| An editor continues from the saved version | A2.7 AC26 | yes |
| The map credits OpenStreetMap | A2.7 AC17 | yes |
| The sign-in popup opens by itself only on the home page | A2.5 AC13 | yes |
| A new filter starts at the first page | A2.7 AC2 | yes |

**Weak tests:** none found among the tests I read, except the gaps in findings 1 and 3. `AC29_theKeysPageHasItsNewAddress` is short, but it fails if the page isn't at its new address. The other criteria were judged by reading or not at all, as listed below.

**Existing tests loosened:** none found in the backend. `GeocodingLogIntegrationTest` now looks for a more exact text (`filled.count`), and `PROGRESS.md` says that the owner approved it, which I can't verify. One A2.2 test was replaced by its opposite because of A2.5 AC12. In the frontend I only looked at removed lines, not at each replacement.

## Claims checked

About 31 claims from `PROGRESS.md` and the specs' "Decisions made during build" were compared with the code: **29 true, 1 false (finding 5), 1 exaggerated (finding 3).** By task:

- **T1 to T5:** no repeated lookup without a what3words key; tokens emptied by V24, and 7 days checked in the query; one service decides the Station; claim and sign-in lock the same row; nginx limits; failed attempts counted before the address check, with the same answer for every reason.
- **T8 to T12:** database checks on replaced Stations; same 404 for a foreign and a missing Station; searches by POST with a fixed list of sort columns; the migration that chooses the owner, and the check in the database.
- **T13 to T16:** 2,000 waiting log lines, no text from libraries stored, deleted after 90 days; errors counted by kind and subject; Admin actions from two databases in one list; refused tags in email templates.
- **T17 to T23:** layers around the email preview; Admins have email limits too; impersonation has no role and no login factor; typed locations are kept; the map server is allowed only for images; the dashboard counts no license tables; the named tests exist.
- **Test count:** 308 frontend tests is right: I ran them. The backend count (1455) wasn't checked.

## Checked, no fault found

- **Security:** impersonation, claims and callsign sign-in, protection of owners, email preview and Content-Security-Policy, personal data in log statements and addresses (except finding 2).
- **Structure:** the changed controllers I read are thin. No fixed colors, `!important` or inline styles in the frontend.
- **By design, so not a finding:** a release also erases names that an Admin entered (A2.5 decision 6).

## Not reviewed

- **Only read, not run:** most of the backend. I ran 12 test classes, not the full `./mvnw verify`, and no browser tests. The claims about browser runs, screenshots, Linux and CI are unchecked. I didn't look into the failed CI run.
- **Not looked at in use:** Night mode, phone layout, keyboard and screen reader use.
- **Tests not read, or only their names:** email template editing and rules, `OlderDataMigration`, `WeeklyUpdate`, `StationSync`, `stations.spec.ts`, `stationMap.spec.ts`, the steps of `adminSetup.spec.ts`, and many frontend tests.
- **Code not read, or only partly:** the account page's Stations panel, several dialogs of the Stations and Users pages, most request records, most CSS.
- **Not searched systematically:** duplicated code, dead code, slow queries with much data.
- My working memory was compacted once during the review. What I read before that comes from my notes. I read the code behind findings 1 and 3 to 5 again afterwards.
