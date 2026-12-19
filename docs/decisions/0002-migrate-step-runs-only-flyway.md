# 0002 — The migrate step runs only Flyway

**Date:** 2026-12-18  **Status:** accepted (owner, option C of Q4); not built yet
**Source:** A1 review finding 4; investigation in `docs/specs/A1-review-fixes.md` R12 and `PROGRESS.md`

## Context
The `migrate` step from 0001 starts the whole app just to run Flyway. With a throwaway `@Scheduled` job added, `migrate` never exited: the backend never started and the API returned 502 after a deployment. A startup runner also ran inside `migrate`, which holds the `ncm_migrator` password.

Options considered:
- **A.** A migrate-only Spring profile that turns off scheduling and startup work. The full app still starts with the strong password, and every future feature must remember to opt out.
- **B.** The official Flyway image. No app code runs, but the image's Flyway version must be kept in step with Spring Boot's by hand.
- **C.** A small migration-only entry point in the backend jar, started instead of the app. It calls Flyway's Java API and exits, without starting Spring.

## Decision
Option C. Only Flyway runs with the `ncm_migrator` password. The Flyway version stays the one Spring Boot manages, and no extra image is needed.

## Consequences
- **Must be built before the first `@Scheduled` job or startup runner** (TASKS.md follow-up).
- The schema name and migrator user are set in two places: the app config and the entry point.
- Expected start command: Spring Boot's `PropertiesLauncher` with `-Dloader.main=<entry point class>`. Check that this works when it's built.
