# M.A3 Groups: sprint plan

**Status:** approved by the owner (2026-12-31). A3.1 to A3.5 are done. A3.7 is built, its review is open  **Covers:** A3.1, A3.2, A3.3, A3.4, A3.5, A3.7

Each sprint's business rules are in its spec: §4 has the acceptance criteria, and §5 the owner's decisions, which win over §3. This file has the order, the technical plan and the tasks.

## Before you start
- A2B.1 must be finished and merged to `develop`, together with the branch `specs/A3-sprint-plans`. If `docs/UI.md` or this file is missing on `develop`, stop and tell the owner.
- Order: A3.1 → A3.2 → A3.3 → A3.4 → A3.5 → A3.7. One branch `sprint/<code>_<YYYY-MM-DD>` from `develop` each. A sprint starts when the one before it is merged.
- A3.6 isn't a sprint here: its tables are in A3.1, and the rest comes in M.A6.

## Every sprint
1. **T0:** create the branch. Write a new `TASKS.md` from the task list below. **Carry over "Needs owner", "Postponed fixes" and "Follow-ups" from the old one:** they are recorded nowhere else. Set Current Focus and the status in `ROADMAP.md`. Add an entry to `PROGRESS.md`.
2. One task is one commit, prefixed with the code, for example `A3.1:`. `./mvnw verify` must be green. If pages changed, also `npm run e2e` and `npm run e2e:setup`.
3. At the end: `./mvnw verify` on Linux too, backend tests in a few random orders, and screenshots at 1280, 375 and 320 pixels in Day and Night mode.

## Rules for all sprints
**Backend**
- Follow the existing split: `GroupService` (User, `@PreAuthorize("@accessRules.user()")`) and `GroupManagementService` (Admin) both use a `GroupRecordService` that doesn't check the caller, like `StationClaimService` and `ClaimRecordService`. Packages `service/group`, `dao/group`, `model/group`, `dto/group`; `…/net` for templates and roll calls.
- Every User change calls `AdminActionService.recordIfImpersonated`. It needs new `ImpersonatedChange` values and an overload for a UUID. Every Admin change needs `adminWithRecentCode()`, `recordAction` and a new `AdminActionKind`. The build tests `EndpointProtectionTest`, `ImpersonatedChangeRecordTest` and `AdminActionRecordTest` check this; searches go on their lists.
- Edits send the `version` back; a conflict is 409. Changes to the managers lock the Group's row, so two requests can't remove the last two.
- Emails go out after the commit, through `BackgroundEmailService`, `EmailLimitService` and templates in a migration (decision 0003).
- Never put callsigns, emails or search texts in a path or query: nginx logs them.
- Flyway numbers: take the next free one (V36 when this was written).

**Frontend**
- All Group pages, also the admin ones, are in `features/groups/`. What another feature needs, such as `CreateGroupDialog`, goes to `components/`, because features can't import each other.
- Reuse what `docs/UI.md` §8 lists, and add new shared parts there. `uiDocument.test.ts` checks the file names.
- Free text with suggestions uses an `<input>` with `<datalist>`. No package is needed.
- New package versions: at least 7 days old, exact, and the same version for all `@tiptap/*`.

## A3.1 Groups Backend
**Spec:** `docs/specs/M.A3/A3.1-groups-backend.md`

**Data model** (UUID keys; `version` on what can be edited; `is_deleted` where history needs it)

| Table | Notes |
|---|---|
| `ncm_group` | `group` is reserved in SQL. Entity `Group` with `@Entity(name = "NcmGroup")`. Name, type, callsign, website, description, date added |
| `group_logo` | Own table (`bytea`), so lists don't load pictures |
| `group_manager` | Group, User, added by, date |
| `group_frequency` | Group, band, frequency, backup, position |
| `group_type`, `net_type`, `band` | Same shape through one `@MappedSuperclass`. Default = no owner (CHECK). Names unique per owner, ignoring capitals |
| `group_preamble`, `group_closing` | Same shape through one `@MappedSuperclass` |
| `net_template` | Group, name, default net name, net type, optional roll call |
| `net_template_band`, `net_template_frequency` | Ordered. Nets get their own tables in M.A4 |
| `roll_call`, `roll_call_callsign` | Ordered callsigns |
| `group_poi`, `group_poi_type` | GeoJSON as `jsonb`; icon as `bytea` |

**Tasks**
- [ ] **T0.** Setup: branch, TASKS.md, ROADMAP, PROGRESS
- [ ] **T1.** Claim dialog text (AC7): `ClaimStationDialog`.
- [ ] **T2.** Lock the Station before its sign-ins in `StationRecordService.deactivate` and `activate`, with a test that runs both at once (AC8).
- [ ] **T3.** Types and bands with their default entries (AC1, AC2).
- [ ] **T4.** Group, managers, frequencies, logo table and `GroupAccessService` (AC3 to AC5).
- [ ] **T5.** Preambles, closings, roll calls, net templates (AC3, AC4).
- [ ] **T6.** POI tables and `util/validators/GeoJsonValidator` (AC6).
- [ ] **T7.** Final check: a test per criterion, screenshots, documents, statuses
- [ ] **T8.** Review of the whole sprint by a fresh agent, findings only, in `REVIEW.md`
- [ ] **T9.** Fixes by another fresh agent. A finding that contradicts the spec or an owner decision is rejected, with the reason

## A3.2 Create a Group
**Spec:** `docs/specs/M.A3/A3.2-flow-create-group.md`

**API:** `GET` and `POST /api/v1/groups`; `PUT` and `GET /groups/{id}/logo`; `GET /group-types` and `/bands`; `POST /groups/{id}/manager-invitations`; `GET /account/group-invitations` with `POST …/{id}/accept` and `DELETE …/{id}`.

**Tasks**
- [ ] **T0.** Setup: branch, TASKS.md, ROADMAP, PROGRESS
- [ ] **T1.** Header and account link (AC1).
- [ ] **T2.** Create and list Groups with types, bands and frequencies, log (AC2, AC3, AC5, AC13).
- [ ] **T3.** Logo: `GroupLogoImages` with `ImageIO`, which reads the size first and decodes with subsampling; nginx `client_max_body_size 5m` only for this path (AC7).
- [ ] **T4.** Managers by callsign, invitations, two email templates, limits, cleanup of expired invitations (AC9 to AC12).
- [ ] **T5.** `/groups` page with cards and invitations (AC2, AC11).
- [ ] **T6.** `CreateGroupDialog` with `onCreated(group)`, `SuggestionField`, frequency rows (AC3 to AC6, AC8).
- [ ] **T7.** Final check: a test per criterion, screenshots, documents, statuses
- [ ] **T8.** Review of the whole sprint by a fresh agent, findings only, in `REVIEW.md`
- [ ] **T9.** Fixes by another fresh agent. A finding that contradicts the spec or an owner decision is rejected, with the reason

## A3.3 Edit a Group
**Spec:** `docs/specs/M.A3/A3.3-flow-edit-group.md`

**Page:** `/groups/{id}`, with sections by path: Group Information (`/groups/{id}`), `/managers`, `/templates`, `/preambles`, `/pois`. All sections stay loaded (UI.md §3). Templates and preambles say "coming later" until their sprints, and POIs until M.A6.

**Tasks**
- [ ] **T0.** Setup: branch, TASKS.md, ROADMAP, PROGRESS
- [ ] **T1.** Endpoints for information and logo (AC2, AC6, AC8).
- [ ] **T2.** Endpoints for frequencies (AC3).
- [ ] **T3.** Endpoints for managers and deletion, with its email (AC4, AC5, AC7).
- [ ] **T4.** Frame of the page; move the shared part of `NetSections` and `useNetSection` to `components/` and `hooks/`, as UI.md §8 asks (AC1). Add to `docs/UI.md` §5: a section may have a path of its own if the spec gives one.
- [ ] **T5.** Information with frequencies edited in the row (AC2, AC3, AC6).
- [ ] **T6.** Managers and deletion (AC4, AC5, AC7).
- [ ] **T7.** Final check: a test per criterion, screenshots, documents, statuses
- [ ] **T8.** Review of the whole sprint by a fresh agent, findings only, in `REVIEW.md`
- [ ] **T9.** Fixes by another fresh agent. A finding that contradicts the spec or an owner decision is rejected, with the reason

## A3.4 Net Templates and Roll Calls
**Spec:** `docs/specs/M.A3/A3.4-flow-create-edit-net-template.md`

**Pages:** section `/groups/{id}/templates`; editor `/groups/{id}/templates/new` and `/groups/{id}/templates/{templateId}`.

**Tasks**
- [ ] **T0.** Setup: branch, TASKS.md, ROADMAP, PROGRESS
- [ ] **T1.** Roll call endpoints (AC7 to AC9).
- [ ] **T2.** Template endpoints with net types and bands (AC3, AC4, AC8, AC9).
- [ ] **T3.** `RollCallDialog` with dnd-kit (AC7).
- [ ] **T4.** Section with both tables (AC1, AC8).
- [ ] **T5.** Editor with `ChipsField` and frequency rows (AC2 to AC6), reusing `useStayOnPage` and `LeaveEditorDialog`, which moves to `components/`.
- [ ] **T6.** Final check: a test per criterion, screenshots, documents, statuses
- [ ] **T7.** Review of the whole sprint by a fresh agent, findings only, in `REVIEW.md`
- [ ] **T8.** Fixes by another fresh agent. A finding that contradicts the spec or an owner decision is rejected, with the reason

## A3.5 Preambles and Closings
**Spec:** `docs/specs/M.A3/A3.5-flow-create-edit-preamble-closing.md`

**Page:** section `/groups/{id}/preambles`, "Preambles & Closings".

**Tasks**
- [ ] **T0.** Setup: branch, TASKS.md, ROADMAP, PROGRESS
- [ ] **T1.** Endpoints for both, with jsoup's `Safelist` (AC4, AC6).
- [ ] **T2.** `RichTextField` and `RichText` with Tiptap and `injectCSS: false`; its styles in a `.module.css` (AC3, AC5).
- [ ] **T3.** Section and dialogs (AC1, AC2).
- [ ] **T4.** Final check: a test per criterion, screenshots, documents, statuses
- [ ] **T5.** Review of the whole sprint by a fresh agent, findings only, in `REVIEW.md`
- [ ] **T6.** Fixes by another fresh agent. A finding that contradicts the spec or an owner decision is rejected, with the reason

## A3.7 Admin: Group Management
**Spec:** `docs/specs/M.A3/A3.7-admin-group-management.md`

**Pages:** `/admin/groups`, `/admin/groups/{id}`, `/admin/groups/types`.

**Tasks**
- [ ] **T0.** Setup: branch, TASKS.md, ROADMAP, PROGRESS
- [ ] **T1.** Search and details (AC1, AC3).
- [ ] **T2.** Changes, managers, restore (AC2, AC4, AC6).
- [ ] **T3.** Default types and bands (AC5, AC6).
- [ ] **T4.** List and menu (AC1, AC7).
- [ ] **T5.** Group page, reusing the sections of A3.3 to A3.5 in read-only mode (AC2 to AC4).
- [ ] **T6.** Page for types and bands (AC5).
- [ ] **T7.** Finish M.A3: statuses, and remove the follow-up "Groups needs its page in the admin portal" from TASKS.md.
- [ ] **T8.** Final check: a test per criterion, screenshots, documents, statuses
- [ ] **T9.** Review of the whole sprint by a fresh agent, findings only, in `REVIEW.md`
- [ ] **T10.** Fixes by another fresh agent. A finding that contradicts the spec or an owner decision is rejected, with the reason

## Checks by hand on the local stack
- A3.2: create a Group with a phone photo as logo; invite an address without an account, sign up with it, accept.
- A3.3: two browsers as two managers: change the same field, and remove each other at the same time.
- A3.4: reorder a roll call by mouse, touch and keyboard.
- A3.5: send a `<script>` directly to the API and look at what is stored.
- A3.7: try every read-only part through the API as an Admin.
