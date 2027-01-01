# Review: sprint/A3.4_2027-01-01 (Net Templates and Roll Calls)

**Reviewed:** 2027-01-01, `git diff develop...796cc1d`
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/UI.md`, `docs/decisions/`, spec A3.4 and the sprint plan

## Verdict
All 9 criteria are implemented and have named tests. There are 5 findings: 3 medium, 2 low. Four are in the pages and one is on the server. I found no way to see or change the Net Templates or Roll Calls of other Groups, and no silent overwriting. Nothing needs the owner before the fixes.

**After T8 (2027-01-01):** all 5 findings were confirmed and are fixed, none was rejected. The outcome is beside each finding.

Frontend paths are below `frontend/src/`. Findings 1 to 4 were shown in Chromium on the local stack (`https://localhost`) with made-up API answers. Finding 5 was shown with a temporary test on a real database. All of this was in a separate clone, which is deleted.

## Findings

### 1. Medium: Back loses a typed Roll Call without a question, if the dialog was opened by its address
- **Where:** `hooks/useCloseQuestion.ts:24`, `components/UnsavedWorkGuard.tsx:22`
- **Rule:** AC2; `docs/UI.md` §5 (a dialog also opens by its address and after a reload); the spec's §6 ("Closing with changes asks first").
- **What happens:**
  1. Open a new Net Template, press "Create New Roll Call", and reload the page. The dialog is open again, because it has an address.
  2. Type a name and callsigns, and press Back.
  3. The dialog closes at once. Up to 200 typed callsigns are gone.

  It is the same in the section (`/templates?new-roll-call`) and for an existing Net Template.
- **Cause:** with two questions, React Router asks only the one that was registered last. If the dialog opens later, that is the dialog's. If both appear at the same time, React registers the inner one first, so the page's question is asked. It knows nothing about the dialog. This is the behavior that T6 warned about, and it fails today, not only after an upgrade.
- **Evidence:** after the reload, Back gave 0 questions and 0 dialogs. Opened with the button, the question came. In a component test, all three addresses failed.
- **Suggested fix:** one blocker for the page. `UnsavedWorkGuard` keeps the only `useBlocker`. An open dialog registers its question in the guard's context, and the guard always asks the dialog first, then the page. `useCloseQuestion` has a blocker of its own only if there is no guard around it, as on My Groups.
  - Don't decide by the order of registration, because that order is the fault.
  - The message "A router only supports one blocker at a time" then disappears too. A test can check that it isn't written.
  - Add tests that open the dialog by its address, in the editor and in the section.
- **Outcome (T8):** fixed in b8c5863, together with finding 2 and nearly as suggested.
  - `UnsavedWorkGuard` has the only blocker of a page. An open dialog registers its question there and is always asked first. If the page has unsaved work too, it asks at the next try.
  - Different from the suggestion: `useCloseQuestion` never has a blocker of its own. It needs a guard around it, so My Groups has one now. That is one way for all dialogs instead of two.
  - A second blocker inside a guard, or a second open dialog with such a question, is refused with an error. Every frontend test now fails on the router's warning, and so do the browser tests that look for errors.
  - The email editor of the admin portal and the page with recovery codes each have one blocker and no dialog with such a question, so they stay as they are. The sign-in popup has no blocker.
  - Tests: the dialog opened by its address in the section and in both editors, the order of the two questions, and a reload in Chromium. In a temporary test I also tried links, Back, a jump of two steps, Forward, Escape, "×" and reload on these pages.

### 2. Medium: after Back, the dialog of a Roll Call stays open over another section
- **Where:** `features/groups/components/RollCallList.tsx:25` and `:92`, `hooks/useCloseQuestion.ts:58`
- **Rule:** `docs/UI.md` §5 ("The Back button closes a dialog"); the spec's §6.
- **What happens:** open Group Information, go to Net Templates, press "Edit" on a Roll Call, then press Back.
  - Without changes, the page behind changes to Group Information, and the dialog stays open over it.
  - With changes, NCM asks. After "Close without saving", the section changes too, but the dialog is still open with everything typed. So the answer did the opposite of what it says.
- **Cause:** this dialog has no address, rightly, because an ID must not be there. Going to another section keeps `RollCallList` in the page, so nothing closes the dialog. `leave` only lets the router go on.
- **Evidence:** in both cases the address was `/groups/{id}` and one dialog was open. With changes, the name still had "Typed".
- **Suggested fix:** for a dialog without an address, let Back close only the dialog and stay in the section, with the question first if something was changed. That fits what the spec says for a page with unsaved work. Build it together with finding 1, and add a test for each of the two cases.
- **Outcome (T8):** fixed in b8c5863. Each dialog says whether it is open because of its address (`hasAddress`). If not, Back closes only the dialog, after the question if something was changed, and the section stays. While a dialog saves, Back does nothing. Four component tests and one in Chromium.
  - **Not changed:** questions without typed text, such as "Delete this Roll Call?", also stay open over the other section after Back. Nothing can get lost there, and most of them are older than this sprint. It is in PROGRESS.md for the owner.

### 3. Medium: the editor can break completely after Bands and rows are removed
- **Where:** `features/groups/hooks/useBandRows.ts:10`, together with `components/FieldRows.tsx:35`
- **Rule:** AC5; nothing typed may get lost.
- **What happens:** choose three Bands, remove two of them, press "Add Frequency", and remove the first row. The editor is replaced by an error page, and everything typed in it is gone. In other orders, a row that was removed comes back empty.
- **How far it reaches:** only if the buttons are pressed without getting the focus. With a normal mouse or the keyboard it doesn't happen: 2,508 random orders with the focus were all right, and so were six tries with a real mouse in Chromium. Some screen readers and voice control may press a button without giving it the focus. I didn't try a real one. It also shows that the rows are right only by luck.
- **Cause:** the rows are changed in two ways. `FieldRows` uses `useFieldArray`, and `useBandRows` shortens the same list with `setValue`. React Hook Form then seems to keep the removed fields and mixes them in at the next "Remove". Leaving a field happens to repair it. The cause is from reading the library; the failure itself is certain.
- **Evidence:** in Chromium, with `button.click()` for these four buttons, the editor was gone. `isEmptyFrequency` read `undefined.trim()`.
- **Suggested fix:** change the rows only with the `append` and `remove` of one `useFieldArray`, which the Bands and the rows share. I didn't try this fix. Test it with the order above. In tests, `press` doesn't set the focus, so they show the fault.
- **Outcome (T8):** fixed in f064fe6 as suggested. The cause is confirmed: after `setValue` with a shorter list, React Hook Form still had the fields of all three rows. "Add" then put its row behind them, and "Remove" moved a removed one to the front. Now everything goes through one `useFieldArray` (`useNetFrequencyRows`), which `FieldRows` gets from outside.
  - Tests: the order above, and random orders of choosing, typing, adding and removing. Two of the three that stay in the tests failed before the fix. After it, 300 random orders passed, two thirds of them without the focus. The order above also works in Chromium with `button.click()`.

### 4. Low: whoever leaves while a Net Template is being saved is brought back
- **Where:** `features/groups/components/NetTemplateEditor.tsx:41`
- **Rule:** AC2. The person chose "Leave without saving".
- **What happens:** press "Create Net Template" on a slow connection, go to My Groups, and answer "Leave without saving". When the answer of NCM arrives, the browser jumps from My Groups to the list of Net Templates and says that it is saved. On a page with unsaved work, its question would come up by itself.
- **Evidence:** with an answer after 2.5 seconds, the address changed from `/groups` to `/groups/{id}/templates`.
- **Suggested fix:** go to the list only if the editor is still open. Add a test with a late answer.
- **Outcome (T8):** fixed in 2984490 as suggested, with a test, and tried in Chromium with an answer after 2 seconds. The Net Template is still saved then, because NCM had it already.

### 5. Low: the limit of 200 own Bands and Net Types can be exceeded with requests at once
- **Where:** `backend/src/main/java/com/ncm/app/service/net/NetChoiceService.java:94`
- **Rule:** the limit in the spec's §6.
- **What happens:** the lock is on the Group, but the limit counts for the User. Two requests for two Groups of the same User both count before the other has saved.
- **Evidence:** a User with 150 Bands sent two Net Templates with 50 new ones each. Both got 201, and the User had 250.
- **Effect:** small. nginx allows about 60 changes a minute from one address, and nothing else breaks.
- **Suggested fix:** before the first new name is saved, lock something that belongs to the User, and count after it. Take this lock always after the one of the Group, so that two requests can't wait for each other. Add a test with two Groups.
- **Outcome (T8):** fixed in 06501c7. From the first typed name on, requests of the same User take turns, with a lock in the database that is only for this. It always comes after the one of the Group, and nobody who holds it waits for another Group. The fixed order of saving that T2 needed against deadlocks is no longer necessary and is gone.
  - The new test sends two requests for two Groups at once: one is saved, the other refused, and the User has exactly 200. Without the lock it failed, and so did the test of T2 with the same 50 Bands, by a deadlock.

## For the owner
Nothing new to decide. I agree with the recommendations of T1 to T6, except one: T6 leaves the two questions of React Router as a risk for later upgrades. It is a fault now (finding 1) and should be fixed in T8.

## Tried and found correct
- **Access:** every endpoint answers a stranger, a former manager and a deleted Group with the same 404, by a test that finds the endpoints itself. Guests, callsign-only visitors and Admins are refused for the Net Types and the Bands. What an Admin does as a User is recorded. By reading, each change starts with `lockAsManager`.
- **Broken on purpose on the server, and noticed by the tests:** the check of Bands of other Users, the Roll Call of another Group, a callsign twice, the limit of 50 Roll Calls, and the lock when a Roll Call is deleted.
- **Broken on purpose in the pages, and noticed:** removing a row that has something in it, choosing the new Roll Call, the form in a form, the older version in `useVersionedForm`, and both parts of `useLinkToken`.
- **Lock order:** by reading, always the Group first, then new Bands by name, then the Net Type. I found no way for two requests to wait for each other.
- **Large requests:** 100 new Bands in one Net Template took 0.6 seconds at first, and 0.3 seconds when they existed.
- **Default net name:** the server refuses `{`, `}`, `{{date}}`, `{Date}`, `{ date }`, `{gr{type}oup}`, line breaks and more than 200 characters. The page has the same rule.
- **AC5:** apart from finding 3, the rows, the label "Primary frequency" and what is sent agreed in random orders of choosing, typing and removing.
- **`useLinkToken`:** the secret leaves the address and every history entry in the tested cases. Keeping the state adds no secret, because NCM never puts one there.
- **dnd-kit:** moving by keyboard works under the real Content-Security-Policy without an error. The focus stays on the handle and the new place is announced. Versions are exact, and its copyright line matches the packages.
- **Changed older tests:** no check was loosened.
- **Pictures:** I looked at four of the builder's: the editor filled in (320, Day), edited (375, Night), after a conflict (1280, Night), and the section (320, Day). Nothing stuck out.

## Not checked
A real phone, a screen reader, Firefox, Safari, dragging by mouse or touch in the browser, and the browser's own list of suggestions. I didn't run `./mvnw verify`, the whole end-to-end tests or Linux again; T6 reports them green.
