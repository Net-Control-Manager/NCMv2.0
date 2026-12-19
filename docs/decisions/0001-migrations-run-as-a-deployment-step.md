# 0001 — Database migrations run as a deployment step

**Date:** 2026-12-16  **Status:** accepted (owner)  **Built in:** A1, T10

## Context
The A1 spec first had the app run Flyway at startup. That gives the running app the `ncm_migrator` password, which can change or drop the whole schema. If the app were ever taken over, the attacker would get that power too. `ncm_app`'s limits only help if the app never holds the stronger password.

## Decision
Migrations are a separate step of a deployment, not part of starting the app. In Docker Compose, a one-off `migrate` service applies them and exits, and `backend` starts only if it succeeded (`service_completed_successfully`). The running backend has Flyway off and never receives `NCM_MIGRATOR_PASSWORD`.

## Consequences
- A deployment can't start the new app against an old schema.
- `migrate` currently starts the full app with the web server off. That breaks once the app has scheduled jobs or startup work; see 0002.
