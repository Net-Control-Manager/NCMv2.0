# Review: sprint/A3.7_2027-01-01 (Admin: Group Management)

**Reviewed:** 2027-01-01, `git diff develop...d304b92`
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/UI.md`, `docs/decisions/`, spec A3.7 and the sprint plan

## Verdict
All 7 criteria are implemented and have named tests, but AC5 has a gap (finding 1). There are 4 findings: 1 medium, 3 low. I found no way for anyone but an Admin to reach the new endpoints, no way for an Admin to change what they may only see, and no change without its record. Nothing needs the owner before the fixes.

**After T10 (2027-01-01):** all 4 findings were confirmed and are fixed, none was rejected. The outcome is beside each finding. For each one, the new tests fail without the fix.

Frontend paths are below `frontend/src/`, backend paths below `backend/src/main/java/com/ncm/app/`. "Temporary test" means a test that I wrote, ran and deleted.

## Findings

### 1. Medium: after an Admin renames a default entry, a page that was open brings the old name back
- **Where:** `service/group/GroupTypeService.java:50` (`changeGroupType`), `features/groups/netTemplateRules.ts:118` (`toChosenOrTyped`), `features/groups/components/GroupNamesForm.tsx:23`
- **Rule:** AC5 and spec §6 ("A new name shows everywhere, also where the entry is already used"); UI.md §9 (no change of someone else is lost without a word).
- **What happens:** renaming doesn't change the version of the Groups and Net Templates that use the entry, and the forms hold the name, not the ID.
  - **Group of a manager:** the page is open and shows the type "Sky". An Admin renames "Sky" to "Cloud". The manager changes only the description and saves. NCM doesn't find "Sky" any more and creates it as the manager's own Group Type. The Group now has that one. Nobody gets a message. Later changes of "Cloud" don't reach this Group, and the filter by type doesn't find it under "Cloud".
  - **Net Template:** the same for its Net Type and Bands, if something is typed and the page loads its data again meanwhile, for example because the manager looked at another browser tab. Without that, the page still knows the ID, and all is well.
  - **Group page of an Admin:** nothing wrong is saved, but the form can't be understood. If something is typed and the data is loaded again, the list shows the new name while the form sends the old one. NCM answers "This isn't a default Group Type". The Admin has to choose another type and then the right one again.
- **Evidence:** a temporary test with the real database: after the rename, the manager's save with version 0 answered 200, and the Group's type was "Sky" with `is_default = false` and the manager as its owner. Two temporary page tests: the Net Template was sent with `"netType":{"name":"Weekly"}` and `{"name":"2m"}` instead of their IDs, and the Admin's list showed "Radio club" while "Club" was sent.
- **Suggested fix:** let what wasn't touched keep its ID.
  - Group Type: take `ChosenOrTypedRequest` (A3.4) for the type in `ChangeGroupInformationRequest` and `ChangeGroupNamesRequest`, and add the ID of the type to `GroupResponse`. The present ID can always stay.
  - Net Template: look up a name first in the Net Template that the typing is based on, and only then in the newest choices.
  - Test both with a rename between loading and saving. I didn't try this fix.
- **Outcome (T10):** fixed, mostly as suggested. Whatever nobody touched is sent with the ID that it was loaded with.
  - **Group of a manager:** `GroupResponse` has `groupTypeId`, and `groupType` in `ChangeGroupInformationRequest` is a `ChosenOrTypedRequest`. That record moved to `dto`, because Groups and nets use it now. An ID counts only if the Group has this type already, or if the manager can choose it. Any other one is 422 `GROUP_TYPE_UNKNOWN`. A typed name works as before.
  - **Group page of an Admin:** different from the suggestion. `ChangeGroupNamesRequest` takes only `groupTypeId`, so an Admin can't send a name at all. The list has the IDs as its values, so it always shows the present name of what is sent.
  - **Net Template:** the form remembers the loaded Net Type and Bands with the names that it got. They are looked up first, also after someone else saved first, when typed Bands stay in the form. If the entry can't be used any more, such as another manager's own Band after the Net Template was deleted, the name is sent as before.
  - **Frequencies of a Group:** they were right already, because the form holds the ID of the Band. New tests make sure of it.
  - **Removed meanwhile:** what the Group or Net Template has already stays. A Group Type that was newly chosen from the list and removed before saving is refused with a message now. Before, NCM silently made the manager's own one of it.
  - **Not changed:** if someone newly picks an entry by its name, it is renamed, and the page loads the new names before saving, the old name counts as typed. That also holds for a new Group, which always sends the name. Nothing that was saved changes by this.
  - Tests: `AC5_whatIsNotTouchedStaysTheSameEntryIfAnAdminRenamesOrRemovesItMeanwhile` and `AC2_aTypeIsChosenByItsIdAndOnlyOneThatTheManagerCanChoose` with the database; `A37_AC5_…` in `GroupInformation.test.tsx` (3) and `NetTemplatePage.test.tsx` (3); `AC5_anUntouchedGroupType…` in `AdminGroupPage.test.tsx`; a step in `e2e/empty-stack/adminGroups.spec.ts`.

### 2. Low: a change can wait forever if NCM asks for its code while another code is being checked
- **Where:** `hooks/useRecentLogin.ts:40` (`answerRequest`)
- **Rule:** the promise in the comment of `useRecentLogin` ("One answer counts for all actions that wait for it").
- **What happens:** the form for the code keeps the `answerRequest` of the moment when "Continue" was pressed, and this one knows only the changes that waited then. If a second change is refused while the code is checked, it joins the list too late. Then `setRequests([])` removes it without an answer. Its button stays busy until the page is loaded again, and the change isn't made.
- **How often:** rarely. Two changes must be on their way at once, and the answer to the second must take longer than typing the code. T5 fixed the usual case, and its test passes.
- **Evidence:** a temporary test of the Group page, with the second answer held back: the first change was sent again, the second wasn't, no dialog was open, and "Add manager" stayed disabled.
- **Suggested fix:** keep the waiting requests in a ref and answer all that are in it at that moment. The state then only says which proof the dialog asks for.
- **Outcome (T10):** fixed as suggested. Test: `AC6_aChangeThatIsRefusedWhileTheCodeIsCheckedIsNotForgotten`.

### 3. Low: after restoring, the page can say wrongly that no manager can log in
- **Where:** `features/groups/restoredGroup.ts:5`, `features/groups/components/AdminGroupState.tsx`
- **Rule:** AC4; messages must be true.
- **What happens:** `managers = []` treats a list that couldn't be loaded like an empty one. The page then says "No manager can log in, so add one under Group Managers", though there may be several.
- **Evidence:** a temporary page test in which only the list of managers failed.
- **Suggested fix:** without the list, leave this sentence out. Only an empty list may say it.
- **Outcome (T10):** fixed as suggested. A list in which every manager is suspended still says it too. Test: `AC4_ifTheManagersCannotBeLoadedTheMessageSaysNothingAboutThem`.

### 4. Low: a NUL character in the search or the type filter gives an error 500
- **Where:** `dto/group/GroupSearchRequest.java:17`
- **Rule:** ARCHITECTURE §5.2 (400 for a faulty request).
- **What happens:** PostgreSQL refuses the character, and NCM answers 500 and writes an "Unexpected error" with its stack trace to the log. Only an Admin can do this, and most likely only with a request made by hand. The searches for Users and Stations had the same fault before this sprint.
- **Evidence:** a temporary test with `"a\u0000b"`: 500 for `text`, for `groupType`, and for the two older searches.
- **Suggested fix:** the existing `@PlainText` on both fields answers 400. The older searches can get it in the same commit.
- **Outcome (T10):** fixed as suggested, in all 10 searches of the admin portal: Groups, Users, Stations, Admins, station tokens, Admin actions, emails, email templates, errors and the system log. `@PlainText` also refuses other control characters and those that turn the direction of a text around. Such a text, for example pasted with an invisible character, gets a 400 now and no longer an empty list. Test: `AdminSearchTextIntegrationTest` finds every search and each of its text fields itself, also new ones.

## For the owner
No new points. I agree with the recommendations in PROGRESS.md (T1, T2, T3 and T5).

## Tried and found right
- **The open question of T3:** a test does cover renaming a default entry to its own name in other capitals. With only the exception for the entry itself removed, `AC5_aNameOfAnotherDefaultEntryIsRefusedAndThatOfARemovedOneIsFree` fails at that step (422 instead of 200).
- **Access:** every service method behind the new endpoints has its own rule, and every change needs a recent code. I tried 5 endpoints as an Admin who acts as a User (403 each) and 4 with the session of an Admin who was removed meanwhile (403 each). On the local stack, a visitor who isn't logged in got 401 from the one I asked.
- **AC3:** the only changes below `/admin/groups` are those of AC2 and AC4. The request for the names has no field for website or description, and a test sends them anyway. An Admin is refused at the managers' endpoints.
- **Record (read in the code):** it is written in the transaction of the change and can't be written outside one. So a change that fails leaves no record. It holds only IDs and fixed texts.
- **At the same moment, with real locks:** two Admins who remove the same entry (204 and 404), one who renames and one who removes it (200 and 409, or 404 and 204), 5 times each, with one record per change that was made. Also "restore" for a Group that was active, while a manager deletes it (200 and 204). Restoring a Group at the very moment when it is being deleted was only read: both lock the Group first.
- **Lock order (read):** a change of a Group locks only that Group, and one of default entries only its list. I found no pair that can wait for each other.
- **Search:** `%` and `_` are searched as they are, the order is always unique, no query per row, at most 100 rows a page. A huge page number gives an empty page. The text is in the body and never in an address, and the requests hide it in logs.
- **Removed entries:** they stay where they are used and are refused elsewhere, for Groups and Net Templates. Existing tests cover it with the database.
- **V43** only adds one email template. It is applied in the local stack, with its data kept.
- **Shared parts:** without `AdminGroupAccess` they use the managers' endpoints and keys as before. The data of Admins and Users have separate keys, and both are removed when the visitor changes.
- **Existing tests that changed:** none is weaker. They have new texts ("Someone else"), new fields and moved steps.
- **Pages:** the 12 browser tests of `e2e/adminGroups.spec.ts` pass, with keyboard and phone width. I looked at 4 of 16 pictures that I took, at 1280 and 320 pixels, in both modes.

## Seen, and not counted as a finding
A Group is also found by the callsign of a manager's deactivated Station, though the page doesn't show that callsign (tried). The comment in `GroupListRepository.java:21` says that managers are found by what Admins see. Finding more is useful here, so only the comment is inexact.

## Not checked
- Firefox, Safari, a real phone, a screen reader and real emails.
- Suspending or deleting a User at the same moment as a change by an Admin: only read, not tried.
- The speed of the search with many requests at once: not measured. I also didn't repeat the builder's measurement with 5,000 Groups.
- `./mvnw verify`, `npm run e2e:setup` and the other browser tests: not run again, because this commit changes documents only.
