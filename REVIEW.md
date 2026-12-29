# Review: sprint/A2.3-A2.4_2026-12-28 (FCC Licenses, Stations and Geocoding)

**Reviewed:** 2026-12-29, `git diff develop...HEAD` (16 commits, up to `376e6eb`)
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/DOMAIN.md`, `docs/decisions/`, specs A2.3 and A2.4

## Summary

No finding blocks the merge, because nothing in the app calls `importStation` yet. Fix 1 and 2 before A2.5 lets people join as a Station: both sign out someone who should stay signed in. `./mvnw verify` passes in this review: 1,068 backend tests, 3 skipped.

"Confirmed by experiment" means that a temporary test, since removed, showed the problem. "Confirmed by reading" means that the code allows it, but I didn't reproduce it.

Paths are relative to `backend/src/main/java/com/ncm/app/`.

## Outcome of the findings (T17, 2026-12-29)

No finding was rejected. Every fix has a test that failed without it, except the two comments.

| Finding | Outcome |
|---|---|
| 1. An Active license that can't be read deactivates its Station | **Fixed** in `246f3ec`. NCM keeps the FCC IDs of Active licenses that it leaves out (V22). Importing them as damaged instead was rejected: A2.3 AC7 says that a license with an invalid callsign isn't imported. An Active license whose FCC ID can't be read still deactivates its Station, because nobody can tell whose it is. |
| 2. The new holder is signed out | **Fixed** in `dabe840`, also for a Station that a join had already deactivated when the update reached it. |
| 3. A join during the import | **Fixed** in `ee4b1c4`. A callsign with a new holder gives a conflict (409) that asks to try again, not `NO_ACTIVE_LICENSE`, because there is an active license. |
| 4. A missed weekly run | **Waits for the owner:** TASKS.md, "Needs owner" 7. |
| 5. No size limits | **Fixed** in `4e0d028`: download 500 MB, unpacked member 1 GB, line 64 KB, `counts` 64 KB. |
| 6. A key that can't be read | **Fixed** in `04377c2`. |
| 7. A lost database connection | **Fixed** in `f972e7f`. |
| 8. Two comments | **Fixed** in `f972e7f`. |
| "For the owner" | **Waits for the owner:** TASKS.md, "Needs owner" 8 to 10. |

## Findings (most serious first)

### 1. (Medium) An Active license that can't be read completely deactivates its Station
- **File:** `dao/license/StationLicenseRepository.java:49` (`findIdsOfStationsWithoutTheirLicense`), with `service/license/LicenseRows.java:59`
- **Broken:** A2.4 AC18 (deactivated if the license is "no longer Active") and the intent of AC19 (bad FCC data never deactivates a Station)
- **Scenario:** The FCC writes one expiry date as `3/10/2030`, or damages one callsign. The license is Active in the file, but NCM leaves it out, and the import succeeds because less than 0.1% is unusable (up to about 820 amateur licenses). The update finds no license for that Station, deactivates it and ends its callsign tokens. No email names the Station; the log only counts "1 skipped". Next week the Station becomes active again, but the tokens stay revoked.
- **Status:** Confirmed by experiment: a GMRS file of 1,101 licenses with one changed date. The Station was deactivated and its token was gone. The AC19 test covers only `is_damaged`, so it can't show this.
- **Fix:** In the exchange transaction, save the FCC IDs of Active rows that were left out, and don't deactivate their Stations. A row whose ID can't be read stays a gap; log it. This needs a new migration. A license with a valid ID, callsign and service code but an unreadable date could also be imported as damaged, which changes a build decision in spec A2.3 §6, not a criterion.

### 2. (Medium) The update can sign out the new holder of a callsign
- **File:** `service/station/StationRecordService.java:104` (`activate`)
- **Broken:** A2.4 AC18 (only the tokens of the deactivated Station's holder end)
- **Scenario:** License 5 changes from W1TST to W1NEW, and new license 9 gets W1TST. After the import, but before the update reaches them, the holder of license 9 joins: Station 5 is deactivated, Station 9 is created, and the browser is signed in as W1TST. The update then makes Station 5 active as W1NEW. Because Station 5 still has its old callsign stored, `activate` ends all tokens of W1TST, which now belong to Station 9. The same happens weeks later if a deactivated Station's license returns with another callsign.
- **Status:** Confirmed by experiment: Station 9 stayed active, its token was gone.
- **Fix:** End the tokens of the old callsign only if the Station is still active at that moment. When a Station was deactivated, `deactivate` already ended them. Add a test with a new holder who is signed in.

### 3. (Low) A join during the import can create a Station from an ended license
- **File:** `service/station/StationImportService.java:31`, `service/station/StationRecordService.java:51`
- **Broken:** A2.4 AC14, AC15, AC18
- **Scenario:** `importStation` reads the license and then looks up the address, which can take many seconds. If the import and the update finish meanwhile, `createStation` still saves the old license. A license that has just ended, or an earlier holder, then has an active Station until the next update, a week later.
- **Status:** Confirmed by reading: `createStation` never reads the license again. The time for it is short.
- **Fix:** In the transaction of `createStation`, read the license again by callsign. Refuse with `NO_ACTIVE_LICENSE` if it is gone or has another FCC ID.

### 4. (Low) A restart during the weekly run loses it for a week, and nobody is told
- **File:** `service/license/LicenseImportService.java:39` and `:63`, `task/FccLicenseTask.java:24`
- **Broken:** A2.4 AC17 and AC18 (the update runs after each import), A2.3 AC15 (Admins are told when an import fails)
- **Scenario:** The server restarts after new licenses are saved and before the Stations are updated. At startup NCM imports only if a license table is empty, so ended licenses keep an active Station and working tokens until the next Monday. A restart during the download, or a backend that is off on Monday at 01:00, also skips the week without an email.
- **Status:** Confirmed by reading: only `startImport` starts the update, and at startup it is called only for an empty table.
- **Fix:** Save when the last whole run ended. At startup, start one if the last Monday 01:00 Central has passed without it. The endpoint for Admins already works as a manual repair. A catch-up at startup is new behaviour, so the owner should agree first.

### 5. (Low) Unpacked data from the FCC's file has no size limit
- **File:** `service/license/LicenseFile.java:141` (`counts`) and `:90` (`rows`)
- **Broken:** The zero-trust rule of spec A2.3 §3.2, and A2.3 AC15
- **Scenario:** The download is limited by the 1 GB of `/tmp`, but not what is inside. `counts` is read into memory as a whole, and so is each line of the other members. An `OutOfMemoryError` isn't a `RuntimeException`, so `LicenseImporter` doesn't catch it: the run stops, the Stations aren't updated, no email goes out, and other requests can fail meanwhile. The staging tables could also fill the disk. It needs a broken or taken-over FCC server.
- **Status:** Confirmed by experiment for `counts`: a zip of 2.2 MB that unpacks to 2.2 GB gave an uncaught `OutOfMemoryError`. The long line and the full disk are plausible, not tried.
- **Fix:** Read at most a few KB of `counts`. Refuse a file if a needed member's unpacked size is above a fixed limit, and count the bytes while reading, because the size in the zip can be wrong. In `requireUndamaged`, also refuse very long lines.

### 6. (Low) A key that can't be read makes geocoding throw, and the new Station isn't created
- **File:** `service/geocoding/GeocodingService.java:172` (`requireKey`)
- **Broken:** A2.4 AC10 ("Nothing is thrown") and AC16 (a new Station is still created)
- **Scenario:** After `NCM_CONFIG_ENCRYPTION_KEY` changes, or while the `ncm_config` database doesn't answer, reading the key throws something other than `BusinessRuleException`. `importStation` then fails with a 500, so nobody new can join with a street address. The weekly update reports "Unexpected error" for each Station that needs a lookup.
- **Status:** Confirmed by experiment with a damaged stored key (`IllegalStateException`). The database that doesn't answer is confirmed by reading only.
- **Fix:** Turn these errors into a failed lookup with the reason "service unavailable", and log them with `ExceptionSummary`.

### 7. (Low) A failed lock check can lose a database connection
- **File:** `dao/license/LicenseImportLockRepository.java:24`
- **Broken:** ARCHITECTURE §3.6 (errors are handled fully)
- **Scenario:** If `isLockedBy` throws, the connection is never closed. The pool drops a connection that is really broken, but after another error, such as a statement timeout, it stays taken until a restart.
- **Status:** Confirmed by reading. Rare.
- **Fix:** Close the connection before throwing.

### 8. (Low) Two comments no longer match the code
- **File:** `service/station/StationTokenService.java:18` says that only signing out, an Admin or a claim ends a token. Deactivating the Station does too (A2.4 AC18, ARCHITECTURE §8). `backend/src/main/resources/application.yml:28` says that the background threads are for emails. The import and the Station update use one of the 8 as well, possibly for hours.
- **Broken:** Documents must match the code
- **Status:** Confirmed by reading.
- **Fix:** Correct both comments.

## For the owner

- **Open question 5 in TASKS.md, two effects to know before confirming:**
  - Until a what3words key is entered, every Station with a street address is looked up again every week, because its what3words address is missing. That uses up to two TomTom requests per Station.
  - A Station that has a county and moves to a place where TomTom gives none is never updated, and is listed every week. Whether TomTom leaves the county empty in some territories needs a real key to check. Accepting an empty county for a new address would avoid it.
- **An outdated FCC file is never reported.** A file that isn't newer is skipped without an email (A2.3 AC4). If the FCC stops publishing, or once gives a file a date far in the future, NCM skips every file and only the log says so. Consider an email when the last import is older than, for example, three weeks.
- **Finding 4** needs your agreement if NCM should catch up on a missed run at startup.

## Checked and fine

- **Criteria:** all of A2.3 AC1-15 and A2.4 AC1-23 have code and a named test. I read the tests for the import, the lock, the endpoint, the weekly update, the emails, the geocoding log and the whole chain in full. Apart from the gaps in findings 1 to 6, they would fail if the feature broke. The other tests I checked by name only.
- **Import:** exchange, backup and limits are in one transaction. The lock is separate from the pool's transactions and ends with the connection. The temporary file and the staging rows are removed after a failure.
- **Stations:** two joins of one callsign wait for each other. Deactivation frees the callsign before a new holder gets it, and tokens end in the same transaction. No path empties a location.
- **Emails:** sent outside transactions, one per Admin, without addresses or coordinates. A failed daily email is repeated the next day.
- **Privacy:** `toString` of locations and licenses is masked, client exceptions with TomTom's web address are dropped, and logs hold only exception class names.
- **SQL:** table names come from enums, everything else is a parameter or quoted CSV.
- **Endpoint:** checked in the service and by path, needs a CSRF token, and records the Admin.
- **Times:** 01:00 and 08:00 use `America/Chicago`.
- **Phone rule:** saved numbers stay until they are changed. The page accepts NCM's own form with an extension.
- **Dependencies:** osv.dev lists no known vulnerability for libphonenumber 9.0.46, hibernate-spatial 7.4.15, jts-core 1.19.0, geolatte-geom 1.11 or the PostgreSQL driver 42.7.14. libphonenumber is the newest release; Spring Boot sets the other versions.

## Not checked

- Real answers of the FCC, TomTom and what3words, real emails, and the update with thousands of Stations.
- The browser tests and the Docker stack weren't run again. PROGRESS.md records both as passing in T15.
