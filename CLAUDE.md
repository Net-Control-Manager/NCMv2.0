# CLAUDE.md — Net Control Manager (NCM)

Read this file at the start of every session. It is short on purpose: details live in `docs/`.

## Start of every session
1. Read `docs/ROADMAP.md` → **Current Focus**.
2. Read the spec it names in `docs/specs/`. If there is none, stop: do not build without a spec.
3. Read `TASKS.md` and take the **first unchecked task**. Work on ONE task at a time.
4. Skim the last few entries of `PROGRESS.md` for blockers and notes from earlier sessions.

## Document map
| File | What it's for |
|---|---|
| `docs/PRODUCT.md` | What NCM is, users, glossary, feature map. **Use glossary terms exactly** in code and UI. |
| `docs/DOMAIN.md` | Entities and relationships. |
| `docs/ARCHITECTURE.md` | Technical rules. **Mandatory.** Read the relevant section before writing code in that area. |
| `docs/UI.md` | Rules for building pages, and which component to use for what. Read it before any UI work. |
| `docs/ROADMAP.md` | Milestones, status, current focus. |
| `docs/specs/` | One spec per feature: rules, screens, acceptance criteria. The spec wins over your judgment. |
| `docs/decisions/` | Why past decisions were made. Don't undo a decision recorded here. |
| `design/` | UI designs (PNG/HTML). Source of truth for how screens look. |
| `TASKS.md` / `PROGRESS.md` | Current sprint tasks / session log. |

## Commands
- Everything (definition of done): `./mvnw verify`
- Backend tests only: `./mvnw -pl backend test`
- Frontend dev server: `cd frontend && npm run dev`
- Frontend checks: `cd frontend && npm run lint && npm run test`
- Regenerate API client after changing endpoints: `./mvnw -pl backend test`, then `cd frontend && npm run generate-api` (`./mvnw verify` does both). After changing an endpoint, commit the regenerated `frontend/src/api/` too: CI fails if it is out of date
- `./mvnw verify -DskipTests` fails on purpose: the frontend needs the API document that the backend tests write
- Local stack: `docker compose up -d --build --wait` (first-time setup is in `README.md`)
- Browser tests, with the local stack running: `cd frontend && npm run e2e`
- Fix formatting: `./mvnw -pl backend spotless:apply`, `cd frontend && npm run format`
- Docker must be running for `./mvnw verify` and for `git commit` (gitleaks hook)

## Non-negotiable rules
Full detail in `docs/ARCHITECTURE.md`. These are the ones most often broken:

**Clean code**
- Simplest code that meets the spec. No code for future features, no "just in case" options.
- Every method does **one thing**. ≤ 20 lines preferred, 40 max. Use guard clauses, not deep nesting.
- Names use glossary terms and say what the thing does. No `process`, `handle`, `data`, `util`, `manager` in class or method names (`util` is allowed only as the package name).
- **Search before you create.** Before writing a helper, mapper, query, component, hook or CSS class, look for an existing one and reuse it.
- No dead code, commented-out code, TODOs without a TASKS.md entry, or unused anything.

**Backend**
- One layered package tree under `com.ncm.app` (controller, service, dao, model, dto, task, util, config, exception; ARCHITECTURE §4.1). Controllers are **thin**: validate, call ONE service method, return. No logic, no branching, no repositories.
- Services hold business logic and `@Transactional`. They return DTOs (records), never entities.
- Controllers and tasks call services only; only services call `dao` and use `model` (ARCHITECTURE §4.4).
- Every state-changing action on a net writes a **timeline entry** and publishes a **NetEventPublisher** event, in the service.
- `NetTimelineEntry` is append-only. Never write code that updates or deletes it.
- Never call `EmailService` inside a transaction: it throws. Commit first, then send, as shown in `docs/decisions/0003-emails-are-sent-outside-transactions.md`. Never change its `@Transactional(propagation = NEVER)` to get around this.
- Schema changes only through a **new** Flyway migration. Never edit an existing one.
- Lombok: only the annotations allowed in ARCHITECTURE §4.7. Never `@Data`.
- Errors: throw domain exceptions from `app.exception`. Never catch-and-ignore.

**Frontend**
- Server data lives only in TanStack Query. Never copy it into component or Zustand state.
- Components render; logic goes in hooks. One component per file.
- Styling: the component's own `.module.css`, using only tokens from `tokens.css`. No hard-coded colors/sizes, no inline styles, no `!important`. Day and Night mode must both work.
- Never edit the generated `src/api/` folder.
- Match `design/` files. If the spec says you design a page, do so. Otherwise, if a design is missing or unclear, use existing components and log it in PROGRESS.md; don't invent a new visual style.

**Security**
- **Security comes first in every design decision** (owner's rule). When options differ in security, pick the more secure one or ask; never trade it away for convenience without the owner's approval.
- No secrets anywhere in the repo. Use env vars and add new ones to `.env.example` with placeholder values.
- Never log emails, phone numbers, passwords, codes or locations.
- Codes and links that give access (2FA, password reset, confirmation) go to `EmailService.sendEmailTemplate` as a `SecretValue`, never as a plain string and never through `sendEmailBasic`. Otherwise the email log keeps them readable.
- Authorization is checked in services, never only in the UI.

**Design decisions** (owner's rule, 2026-12-28)
- Choose the best design, never the one that avoids changing a document (ARCHITECTURE, PRODUCT, DOMAIN, a spec or a decision record). "It needs no doc change" or "it needs no approval" is not a reason to pick an option.
- If the best design conflicts with a document in a meaningful way, don't build around the conflict. Bring it to the owner: what the document says, what the better design is, and why it's better (correctness, security, simplicity, what callers need). Recommend that design. The owner decides and approves any document change. In unattended sessions, write this under "Needs owner" in TASKS.md and move to the next task.

## Things you must NOT do without the owner's approval
Stop, write the question in `PROGRESS.md` under "Needs owner", and move to the next task:
- Add, remove or upgrade a dependency.
- Change anything in `docs/ARCHITECTURE.md`, `docs/PRODUCT.md` or `docs/DOMAIN.md`.
- Weaken, skip or delete a test, ArchUnit rule, lint rule or quality gate.
- Change a spec's business rules (you may fill in section "Decisions made during build").
- Anything the spec doesn't cover where more than one reasonable answer exists.

## Workflow for each task
1. Re-read the spec section the task points to.
2. Plan briefly: which files change, which existing code you'll reuse.
3. Write tests for the task's acceptance criteria, named after them (e.g. `AC3_rejectsDuplicateCallsign`).
4. Implement.
5. Run `./mvnw verify` until it passes.
6. Self-review the diff against "Non-negotiable rules" above. Fix anything that breaks them.
7. Check the task off in `TASKS.md`, add an entry to `PROGRESS.md`, commit.

## Definition of done
- `./mvnw verify` passes.
- Every acceptance criterion the task covers has a named test.
- No rule in this file or ARCHITECTURE.md is broken.
- TASKS.md and PROGRESS.md updated.
- When a whole feature is done: set its status in ROADMAP.md and update the spec's "Decisions made during build" to match what was built.

## Git
- One branch per session or sprint: `sprint/<YYYY-MM-DD>` (or the name the owner gives). Tasks run in order on that branch.
- One task = one commit. Message format: `<roadmap-code>: <what changed>` (e.g. `A2.3: add duplicate-callsign check to check-in`), so any single task can be reverted with `git revert`.
- **Commit locally only.** Never push, open pull requests, or run any command that contacts GitHub (`git push`, `gh`). The owner pushes and merges after review.
- Never commit to, merge into, or rewrite `main` or `develop` locally. Never rewrite history on the sprint branch (no rebase, amend of earlier tasks, or reset of committed work).
- Never commit `.env` or anything resembling a credential. If gitleaks blocks a commit, remove the secret; never bypass the hook.

## When stuck
After **3 failed attempts** at the same problem:
1. Revert your changes for that task.
2. Write in `PROGRESS.md`: what you tried, the error, your best guess at the cause.
3. Add it to "Blocked" in `TASKS.md`.
4. Move to the next task that doesn't depend on it. If none, stop.
Never get unstuck by loosening a test, rule or type.

## Unattended (overnight) sessions
- Run only on the owner's isolated development machine. Never run unattended against production, the production database, or with production secrets.
- Same rules, no exceptions. Quality over quantity: finishing 3 tasks properly beats 8 sloppily.
- Don't ask questions; follow "Things you must NOT do" and "When stuck" instead.
- Before stopping, write a PROGRESS.md summary: tasks done, tasks blocked, anything marked ⚠️ for owner review.

## Review sessions
When the owner asks for a review (usually in a fresh session, before merging):
1. Don't change any code. Produce findings only.
2. Read `docs/ARCHITECTURE.md`, this file, and the spec for the work under review.
3. Review the diff (`git diff main...<branch>`) against:
   - the spec's business rules and acceptance criteria: is every AC implemented and tested?
   - Non-negotiable rules above: thin controllers, one-task methods, no duplication, layer boundaries, tokens-only CSS
   - things checks can't catch: unclear names, logic in the wrong layer, missing timeline entries/events, missing authorization checks, untested edge cases
4. Search the codebase for existing code the change should have reused.
5. Write findings to `REVIEW.md`, most serious first, each with file, line, the rule broken, and a suggested fix. Say "no findings" if there are none, and don't invent issues to fill the list.

## PROGRESS.md entry format
```
## YYYY-MM-DD HH:MM — <task id>
- Result: done | blocked | partial (reverted)
- What changed: …
- Reused: <existing code you reused>
- ⚠️ Owner: <anything needing review or a decision>
```

## Lessons learned
Add one line here whenever the same mistake happens twice.
- (none yet)