# Review: sprint/A3.1_2027-01-01 (Groups Backend)

**Reviewed:** 2027-01-01, `git diff develop...b6ece72`, all files
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/DOMAIN.md`, spec A3.1, the sprint plan, and §4 and §5 of specs A3.2 to A3.5 and A3.7

## Verdict
No fault that a visitor can reach today. All 8 criteria are implemented. There are 4 findings: 2 medium, 2 low. Three of them are missing tests for code that is right. None needs the owner, and none needs a new migration.

**After T9 (2027-01-01):** all 4 findings were confirmed and are fixed, none was rejected. The outcome is beside each finding.

Java paths are below `backend/src/main/java/com/ncm/app/` unless they start with `backend/`.

## Findings

### 1. Medium: a small, hostile GeoJSON passes the validator and makes PostgreSQL use 1 GB of memory
- **Where:** `util/validators/GeoJsonValidator.java:22-48`, with the CHECK in `backend/src/main/resources/db/migration/V39__create_group_pois.sql:22-23`
- **Rule:** AC6 and spec §5.1 (the validation is built now); security first.
- **What happens:** the validator looks at neither the size nor the numbers. PostgreSQL writes `1e131000` out as 131,001 digits when the CHECK measures `length(geo_json::text)`. So the limit of 100,000 characters causes the load instead of preventing it.
  - Coordinates with 11,000 such numbers are about 99 KB. The validator accepts them. In the development database, the same conversion took a second and ended with "string buffer exceeds maximum allowed length (1073741823 bytes)".
  - 2,000 such numbers (18 KB) became a text of 262 MB.
- **Also accepted by the validator, but refused by PostgreSQL:** `1e200000` and `1e999999999` ("value overflows numeric format"), and the half character `\ud800`. They would be an unexpected error (500) instead of a clear answer. PROGRESS.md (T6) notes this only for `\u0000`.
- **Also accepted:** a text of 20 MB.
- **How serious:** nothing calls the validator yet, so it can't be used against NCM today. M.A6 would rely on it.
- **Evidence:** the validator with a temporary test; PostgreSQL with single SELECTs that stored nothing.
- **Suggested fix:** in the validator, refuse a text over 100,000 characters before parsing, every number that isn't finite as a `double` or is absurdly long when written out (coordinates need nothing beyond a few hundred), and texts with `\u0000` or half characters. Check the whole document, not only the coordinates, because a number in `properties` does the same. Add a test for each. No migration: the CHECK can stay as a last barrier.
- **Outcome (T9):** fixed in cad266a. The validator now refuses a text over 100,000 characters before parsing it, a number with more than 100 digits when written out, `\u0000` and half characters, in every part of the document. It also refuses a text that would be over 100,000 characters as PostgreSQL writes it. A test stores the longest accepted lists of 13 kinds of values in the real database. On the old validator, 31 of the 91 test runs failed.

### 2. Medium: no test notices if the lock on a callsign's earlier holder is removed
- **Where:** `service/station/StationRecordService.java:41` (`lockActiveByCallsign`); missing in `backend/src/test/java/com/ncm/app/service/station/ClaimDuringUpdateIntegrationTest.java`
- **Rule:** AC8; CLAUDE.md, "every acceptance criterion has a named test".
- **What happens:** the code is right. With `findActiveByCallsign` in its place, all existing Station tests still pass, but a real deadlock is back.
- **How to reproduce:** Station 5 is active as W1OLD and signed in. Station 7 is deactivated, and its license now has W1OLD. Run `findOrActivateStation` for 7 and a claim of 5 at once, the update first. Without the lock PostgreSQL reports "deadlock detected". With it, the claim is refused with "This Station has just ended".
- **Suggested fix:** add this case to `ClaimDuringUpdateIntegrationTest`, in both orders. It fits `runAtOnce` as it is.
- **Outcome (T9):** fixed in b3f2394, in both orders. Without the lock both new tests fail. With the update first, PostgreSQL reports "deadlock detected". The Stations have other numbers than in the example above.

### 3. Low: the lock in `updateDetailsAndLocation` has no test either
- **Where:** `service/station/StationRecordService.java:91`
- **Rule:** AC8.
- **What happens:** the code is right. With `findById` in its place, all Station tests pass. The weekly update uses this path for a changed address, and without the lock it could again fail with a version conflict during a claim. The existing test covers only `updateDetails`.
- **Suggested fix:** run `AC8_aChangedLicenseIsCopiedAlthoughAClaimChangesTheStationToo` for this method too.
- **Outcome (T9):** fixed in b3f2394, as suggested. With `findById` the new test fails.

### 4. Low: the access check has no test for an Admin who acts as a User
- **Where:** `backend/src/test/java/com/ncm/app/service/group/GroupAccessServiceIntegrationTest.java`
- **Rule:** AC5; spec A2.7 AC10. Every later sprint relies on this check.
- **What happens:** the code is right, as a temporary test showed. Acting as a manager passes. Acting as another User gets the 404. After 30 minutes, or if the User is suspended, the access rule refuses it. Nothing in the repository checks this for Groups.
- **Suggested fix:** one test for the first two cases. The time limit has its own tests in A2.7.
- **Outcome (T9):** fixed in 76814df, as suggested. If the check asks for the Admin instead of the User, the new test fails.

## For the owner
Nothing new. The points for review in PROGRESS.md (T1, T4, T5, T6) are reasonable, and nothing found here speaks against them.

## Tried and found correct
**Criteria**
- AC1, AC2, AC4, AC5, AC6, AC8: I broke 9 rules in a copy of the repository. 7 were noticed by the named tests: the access rule, deleted Groups, blocked accounts, deleted entries, empty coordinates, the lock on the license's own Station, and the lock before deactivating and copying details. The other 2 are findings 2 and 3.
- AC3: read. The tests change the order and read it again from the database.
- AC7: read. The text has everything the criterion asks for, and is the same for every callsign.

**Locks**
- Order everywhere: callsign, then Stations from the oldest, then the account. Claims, releases, sign-ins, changes by Admins, the link to a previous Station and the weekly update all keep it. Nobody asks for the callsign lock while holding a Station.
- No stale data: each method reads the Station with the lock itself, in its own short transaction, and sessions don't stay open between transactions (`open-in-view: false`).
- The lock that sign-ins now also take in `findOrActivateStation` is short: no address is looked up during it.

**Access check**
- The same 404 for another User, another Group's manager, a deleted Group and an unknown one. Guests and Admins get the same refusal whether or not the Group exists (spec §6).

**Migrations V36 to V39**
- `ncm_app` can read and write rows in all 16 tables and can't empty them with TRUNCATE.
- All 28 links exist. The ones that lists need have an index. Those without one (who added something, the type of a Group, the band of a frequency) point to rows that are never erased.
- The tables match the plan and DOMAIN.md. By reading §4 and §5 of A3.2 to A3.5 and A3.7, I found nothing that needs a rebuild: invitations get their own table in A3.2, a removed default entry keeps its place, and a restored Group keeps its managers. M.A6 has no spec yet, so only its data model could be compared.

**GeoJSON**
- Refused: NaN, Infinity, 5,000 levels of nesting, numbers of more than 1,000 digits, comments. If a key is there twice, validator and PostgreSQL both take the last one.

**Older tests**
- Only setup and cleanup changed in `ImpersonationIntegrationTest` and `StationClaimServiceIntegrationTest`. No check was loosened.

**Code rules**
- No layer broken, no entity leaves a service, no needless code beyond what the plan asks for.

## Not checked
- The full `./mvnw verify`, the browser tests, Linux and random orders: the results in PROGRESS.md are the builder's. I ran the Station, Group, GeoJSON and type tests only.
- The claim dialog in a browser, and a claim with a real license.
