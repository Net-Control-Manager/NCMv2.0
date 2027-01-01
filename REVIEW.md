# Review: sprint/A3.3_2027-01-01 (Edit a Group)

**Reviewed:** 2027-01-01, `git diff develop...782f1c5`
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/UI.md`, `docs/decisions/`, spec A3.3 and the sprint plan

## Verdict
All 8 criteria are implemented and have named tests. There are 3 findings: 2 medium, 1 low, all in the pages. I found none on the server: no way to see or change the Group of others, no silent overwriting, and no deadlock. Nothing needs the owner before the fixes.

**After T9 (2027-01-01):** all 3 findings were confirmed and are fixed, none was rejected. The outcome is beside each finding.

Paths are below `frontend/src/`. Each finding was shown with a temporary test in a separate clone. There, the API was made up.

## Findings

### 1. Medium: a logo of another manager can be replaced or removed without a word
- **Where:** `features/groups/hooks/useLogoForm.ts:16`, `features/groups/components/GroupLogoPart.tsx:15` and `:61`
- **Rule:** AC6 ("never overwrite each other silently"). `docs/UI.md` §9: "Send the version that the typing is based on, never just the newest one".
- **What happens:** both send the version of the logo that the page has at the moment of saving. The page loads the Group again by itself, for example when the visitor comes back to the tab or saves something else on the page.
  1. Manager A chooses a new logo file and doesn't save yet.
  2. Manager B uploads another logo.
  3. A's page loads the Group again. The small picture changes, without a message.
  4. A saves. NCM gets B's version, sees no conflict, and B's logo is gone for good.

  "Remove the logo?" has the same gap while the question is open. The picture is behind the dialog then.
- **Evidence:** in both cases the page sent the version `theirs`, and not `old`, which was shown when A began.
- **Suggested fix:** remember the version when the file is chosen or the question is opened, and send that one. After a 409, take the newest version, as now, because the message then says what will be replaced. Add a test for each of the two.
- **Outcome (T9):** fixed in a741459. The page remembers the version when the file is chosen or the question opens. After a refusal it takes the version that the message is about, and not one that comes later. If the file is given up, the page follows the newest logo again.
  - **The same mistake elsewhere:** removing a frequency had it too. While the row asked "Yes, remove it", a newer version could load and was then sent. It now sends the version from when the question was asked.
  - **Checked by reading, and right already:** the information, changing a frequency and the order. Removing a manager, withdrawing an invitation and deleting the Group have no version, as decided in the spec's §6.
  - Five new tests. Each part of the fix was taken out once, and a test failed each time.

### 2. Medium: what someone types while a form is being saved is lost
- **Where:** `features/groups/hooks/useInformationForm.ts:44`, `features/groups/hooks/useFrequencyEditor.ts:65`. By reading, `features/groups/components/AddManagerForm.tsx:27` and `features/groups/hooks/useLogoForm.ts:23` have the same pattern.
- **Rule:** AC2 and AC3. The spec's §6 and the page promise that nothing typed is lost.
- **What happens:** while saving runs, only the button is disabled (`components/Form.tsx:46`). The fields stay open. When the answer comes, the form is reset to what was sent, or the row closes. Anything typed meanwhile is gone, and the page says "The information is saved." Saving also waits until the Group is loaded again, so on a slow phone this can take seconds.
- **Evidence:** "First" was being saved, and the name was changed to "First and more". After the answer the field had "First". A frequency that was corrected while it was being saved closed with the old text.
- **Suggested fix:** for the information, keep fields whose value differs from what was sent, and base them on the new version. `takeOver` already does nearly this after a conflict. For the frequency, the new manager and the logo, the simplest is to make the fields read-only while saving. Don't use `disabled` for it, because that takes the focus away. Add a test for the information and one for the frequency.
- **Outcome (T9):** fixed in 462f2c4, in the shared fields and not in each form. While a form is being saved, text fields are read-only, a list offers only the chosen entry, and the checkbox, the file field and the buttons "Add", "Remove" and "Discard my changes" do nothing. The field keeps the focus, and is marked as read-only for screen readers (not tried with a real one).
  - I chose this for the information too, instead of keeping what is typed meanwhile: one rule for all forms, and nobody wonders which text was saved.
  - It covers all forms of NCM: this sprint's, the dialog of A3.2, and the older ones, such as the email templates, which had the same problem by reading. Rows edited in admin tables use the same fields.
  - Found while fixing: saving the information without a change reset the form halfway, which would have opened the fields too early. Fixed and tested.
  - The rule for new fields is in `docs/UI.md` §9, for A3.4 and A3.5.
  - Tests: one with every kind of field, four for the page of a Group, and one in Chromium that types while saving. Ten parts of the fix were taken out one by one, and a test failed each time.

### 3. Low: "… is deleted" and "You no longer manage …" come back later, also for the next person
- **Where:** `features/groups/components/GoneGroupMessage.tsx:8`, `features/groups/hooks/useGoneGroup.ts:19-20`
- **Rule:** privacy, security first. It is also wrong information. This answers point 5 of T7 in PROGRESS.md, which recommends keeping the name in the history entry. I disagree.
- **What happens:** the text stays in the history entry of My Groups and is shown again each time that entry is opened.
  - On a shared computer, someone logs out and the next User logs in in the same tab. If that User goes Back to this entry, My Groups tells them the name of the other User's Group, and puts the focus on it.
  - Someone leaves a Group, is invited again and accepts. The page then says both "You no longer manage X" and "You now manage X".
  - Going Back to My Groups says it again, as if it had just happened.
- **Evidence:** temporary tests showed the text again after Back, and both messages together. The case with two Users follows from the first test: the message depends only on the history entry, and not on who is logged in. I didn't play it through with two logins.
- **Suggested fix:** when My Groups opens, keep the text in the component and replace the history entry with one without it. Then it is shown once. Hide it also when an invitation is answered.
- **Outcome (T9):** fixed in ae0c524, as suggested. My Groups takes the text out of the history entry when it opens, and hides it as soon as an invitation is answered.
  - **Played through with two Users in one tab**, on a real NCM: one leaves a Group and logs out, the other logs in and goes Back to My Groups. Without the fix the second User read "You no longer manage …" with the name of the Group. With it they don't. This is now part of `e2e/empty-stack/groups.spec.ts`.
  - The way back after a login was checked too: it remembers only the address, never this text.
  - Point 5 of T7 in PROGRESS.md no longer applies. The rule is in `docs/UI.md` §9.

## For the owner
Nothing new. Apart from point 5 of T7 (finding 3), I agree with the recommendations of T2, T3 and T7.

## Tried and found correct
- **Tests fail when a rule is broken:** I broke 12 rules on the server in two rounds, and at least one test failed for each.
  - Round 1: the second check of the manager after the lock, suspended managers counted as active, an invitation of another Group, the version of the information, the version of the order, the recent login.
  - Round 2: reading the invitations without a check, a frequency of another Group, a manager of another Group, invitations after a deletion, the address sent together with a callsign, the version of the logo.
- **Two requests at once:** every change of a Group locks the Group first. Nothing that locks a Station or a User account locks a Group afterwards, so they can't wait for each other. A temporary test ran 25 rounds with five requests at once: accept an invitation, remove, leave, add by callsign, and delete the account, which also releases its Station. No deadlock and no error 500. The claim of a Station and blocking by an Admin I checked only by reading.
- **Last manager:** if an Admin blocks the only other manager at the same moment as someone leaves, no active manager may be left. That is the same as leaving first and being blocked afterwards, which the specs allow.
- **Access:** the 404 is the same at every endpoint for a stranger, a former manager of a deleted Group, and a Group that doesn't exist. In the browser, a guest, a visitor with only a callsign, and an Admin get to the login page.
- **Conflicts:** after a refused order, the chosen order stays and a frequency that someone added goes to the end. The information and the frequencies keep the version that the typing is based on.
- **Logging out with unsaved work** goes to the login page, and the typed text is no longer shown.
- **Deletion and emails:** sent after the commit, one after the other, at most 10 per hour for one User. Adding someone by callsign is limited to 3 emails per hour for them, so deleting Groups is no good way to fill an inbox.
- **Privacy between managers:** never callsign and address together. Inviting the address of someone who is already a manager gives the same answer as any other address (by reading).
- **nginx:** six spellings of the address (also `//`, `%73`, `/../` and a `/` at the end) all reach the limit. With 60 requests in a row, 54 got through and 6 were refused. 80 reads in a row weren't limited. The security headers are the same as elsewhere.
- **Pages that fail to load** for another reason still say so and offer "Try again". They don't say "This page doesn't exist".
- **Changed older tests:** no check is loosened. `AC7_severalFirstUploadsAtOnceAllSucceed` now expects one success and two conflicts, as AC6 asks.
- **Screenshots:** I looked at five of the builders' pictures (1280, 375 and 320 pixels, Day and Night mode) and found nothing wrong.

## Not checked
The complete `./mvnw verify`, the browser tests, Linux and random orders (I rely on T7 for these), Firefox, Safari, a real phone, a screen reader, and real emails.
