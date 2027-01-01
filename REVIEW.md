# Review: sprint/A3.2_2027-01-01 (Create a Group)

**Reviewed:** 2027-01-01, `git diff develop...67d1046`
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/UI.md`, `docs/decisions/`, spec A3.2 and the sprint plan

## Verdict
All 13 criteria are implemented and have named tests. There are 6 findings: 1 high, 1 medium, 4 low. The high one must be fixed before the merge: one logged-in User can stop NCM for everyone with small logo files. I found no way to see or change Groups, logos or invitations of others. No finding needs the owner.

**After T9 (2027-01-01):** all 6 findings were confirmed and are fixed, none was rejected. The outcome is beside each finding.

Java paths are below `backend/src/main/java/com/ncm/app/`, and page paths below `frontend/src/`.

## Findings

### 1. High: waiting logo uploads block all of NCM
- **Where:** `service/group/GroupLogoImages.java:52-53` (the file is read, then the request waits without an end), `:43` (`MAX_SCANS = 50`), `docker/nginx/ncm.conf.template:90-94`
- **Rule:** AC7, spec §6 ("small files that break these rules could keep the server busy"); security first.
- **What happens:** files are decoded one at a time, and every other upload waits as long as it takes. Each one holds one of Tomcat's 200 threads (the default, nothing else is set) and up to 5 MB of memory. When all threads wait, NCM answers nobody.
- **How to do it:** a JPG with 25 megapixels and exactly 50 passes is allowed. Mine has 145 KB and took 5.6 seconds to decode; the slowest photo in PROGRESS.md (T3) took 1.2. nginx lets one address send 60 per minute, which is about 336 seconds of work per minute. By calculation the threads of NCM are used up after 3 to 4 minutes, from one address and with one account. Several addresses are faster.
- **Evidence:** a temporary test with the real Tomcat and database. While 205 such uploads waited, `GET /api/v1/session` took 19.3 seconds. It was answered only because 5 uploads were finished by then. With a steady supply it would not be answered at all.
- **Suggested fix:**
  1. Let only a few uploads wait, for a short time (`tryAcquire` with a limit), and do it **before** the file is read. Refuse the others with a clear text, such as "NCM is busy with other logos. Try again in a moment." The dialog already offers to try again.
  2. Make the worst file cheaper: limit passes times pixels, and not only the passes. Photos have about ten passes.
  3. Give the logo a stricter limit of its own in nginx. Nobody needs 60 logos per minute.
  4. Tests: a full queue is refused at once, and the refused file is not read.
- **Outcome (T9):** fixed in 4eb3309, all four points, and the dialog in 5c6c9ff.
  - At most 5 uploads are in NCM at once: one is decoded, 4 wait for at most 3 seconds. All others are refused at once with "NCM is busy with other logos. Try again in a moment." A file is read only when it is its turn. The dialog keeps the chosen file, so one click sends it again.
  - Passes times pixels: at most 12 passes at 25 megapixels. The slowest file I could make takes 2.4 seconds to decode instead of 5.6. Photos with 12 megapixels can have up to 24 passes.
  - The passes are now counted as Java's decoder finds them. Before, a short video or second picture behind a phone's photo counted too, so such photos could be refused. 1.2 million damaged files: never fewer passes counted than Java decoded.
  - nginx: 10 logos at once and 10 per minute for one address, and at most 10 open uploads. nginx passes a file on only when it has all of it, so a slow upload keeps no thread of NCM busy. A refusal by nginx now has a text that the dialog shows.
  - Measured on the real stack: one account, 300 uploads at once, past nginx and directly to the backend, which is worse than visitors can do. While they ran, `GET /api/v1/session` was asked through nginx all the time.

    | | Before | After |
    |---|---|---|
    | The review's file (50 passes) | not answered: cut off after 60 seconds | 0.34 s in the middle, 0.60 s at most |
    | The worst file that is allowed now | | 0.42 s in the middle, 1.03 s at most |
    | 100 files of 5 MB at once | not measured | 0.07 s in the middle, 0.20 s at most |
    | Through nginx, 10 addresses with 30 each | not measured | 0.4 s in the middle, 1.8 s at most |
    | Uploads answered | 12 in 60 seconds, the others cut off | all, and no request failed |

    Without load it takes about 0.01 seconds. The attackers ran on the same computer and used its processor too. 100 very slow uploads at once: nginx kept 10 open and refused 90, none reached NCM, another address uploaded logos as usual, and `GET /session` took 0.005 seconds.
  - What remains: someone with several addresses can keep the logo queue full. Others then see "busy" for their logos. Nothing else of NCM is affected.

### 2. Medium: after a lost answer, changes to the form are silently dropped
- **Where:** `hooks/useCreateGroup.ts:19-25`
- **Rule:** AC3 ("creates the Group with all its information").
- **What happens:** the answer to "Create Group" gets lost, though NCM created the Group. The User sees "NCM could not be reached", corrects for example the website or a frequency, and tries again. The dialog finds the Group by name and callsign, uses it, and reports success. The correction is never sent. Until A3.3 is built, the User can neither see nor repair this.
- **Evidence:** a temporary test: the only website sent was the old one, and the dialog closed as if all was saved.
- **Related:** if name or callsign is changed before the next try, a second Group is created.
- **Suggested fix:** the decision in §6 (never twice) stays. Remember what was sent in the lost try. If the Group is found and the form differs from that, say so in the second step of the dialog: "Your Group was already created with what you entered first. Your later changes aren't saved." Add a test.
- **Outcome (T9):** fixed in 5c6c9ff. The dialog says in its second step that the later changes aren't saved, except for the logo and the managers, which are sent afterwards anyway. The related case is fixed too: NCM looks for the name and callsign that were sent, so a corrected name no longer makes a second Group.

### 3. Low: a refused manager counts toward the limits
- **Where:** `service/group/GroupInvitationService.java:74-75` and `:89-91`
- **Rule:** spec §6, "Limits": "Refused invitations and emails that fail don't count."
- **What happens:** the invitation is counted first and then saved. If saving is refused, nobody takes the count back. Two requests with the same callsign at once answer 204 and 409 and send one email, but count as 2 of 20 for the User and 2 of 3 for the receiver. The same happens if the Group is deleted in that moment.
- **Evidence:** the existing test for two at once, with a look at `email_limit`: 2 and 2 instead of 1 and 1.
- **Suggested fix:** take both counts back if saving fails, as `EmailLimitService.send` does for a failed email. Add the count to `AC9_theSameCallsignTwiceAtOnceIsAddedOnce`.
- **Outcome (T9):** fixed in b312297, for callsigns and addresses. The test has the count, and a new one deletes the Group in that moment. Both fail without the fix.

### 4. Low: the most that the dialog allows can go over nginx's limit
- **Where:** `lib/groupRules.ts:6` (`MAX_NEW_MANAGERS = 20`), `docker/nginx/ncm.conf.template:84-94`
- **Rule:** AC3, AC12.
- **What happens:** a Group with a logo and 20 managers needs 22 changes in a row. nginx lets 21 through at once and then one per second. If NCM answers them all within about a second, the last manager fails with "NCM could not be reached", which isn't true. "Try again" then works. People behind one shared address reach the limit sooner.
- **Evidence:** 22 requests in a row to the local stack: 21 reached NCM, the last got 429.
- **Suggested fix:** raise `burst` for the location of Groups and invitations to 40, as for signing in with a callsign. The logo gets its own limit with finding 1.
- **Outcome (T9):** fixed in 4eb3309. A new browser test sends 22 at once to the real nginx. With the old value of 20 the last one got 429. If someone does reach the limit, the dialog now says so instead of "could not be reached".

### 5. Low: the check for plain text lets invisible characters through
- **Where:** `util/validators/PlainTextValidator.java:11-13`
- **Rule:** its own purpose: "only characters that a person can have typed on purpose", because others "can hide something in a list".
- **What happens:** in Java, `\p{Cntrl}` means only the ASCII control characters. Accepted are a name made only of zero-width spaces (U+200B), which looks empty, characters that turn the direction of the text around (U+202E), and the control characters U+0080 to U+009F. An invited person sees this name when deciding whether to accept.
- **Evidence:** the same pattern tried directly in Java.
- **Suggested fix:** also refuse U+0080 to U+009F, U+2028, U+2029 and the direction characters, and need at least one visible character in a line. Don't refuse all of `\p{Cf}`: the joiner U+200D belongs to some emojis and scripts.
- **Outcome (T9):** fixed in 0720b57. Also refused are a line with only signs that look empty, such as U+3164, and U+061C, U+200E and U+200F, which change the direction too. Emojis with a joiner and Persian text are accepted.

### 6. Low: three rules of the dialog have no test that notices when they break
- **Where:** `hooks/useCreateGroup.ts:21-24` (the callsign is compared too), `components/FieldRows.tsx:63` (the most rows), `components/NewGroupOutcome.tsx:24` (focus in the second step)
- **Rule:** CLAUDE.md, tests for what the spec decides (§6, "Never twice" and "At most 20 at once").
- **What happens:** the code is right. I removed each of the three, and all tests of the dialog, the page, the routes and the query client still passed.
- **Suggested fix:** one check for each: a new Group with the same name and another callsign isn't taken; "Add Manager" can't be used after 20 rows; the focus is in the second step.
- **Outcome (T9):** three tests in 5c6c9ff. I broke each rule again, and exactly its test failed.

## For the owner
Nothing new. I agree with the recommendations in PROGRESS.md (T2 to T6).

- **Changed e2e test** `AC14_aNewPasswordEndsTheLoginsInOtherBrowsers`: justified. AC11 and §5.3 need the way from the email to My Groups through the login, and §6 records the rule for all pages. No spec says that a normal login ends at the home page. A2.2 AC10 is about signing up, and that is unchanged. What the test checks about the password is the same.

## Tried and found correct
**Broken on purpose, in a copy**
- Server: 10 rules. All were noticed: suspended Users by callsign, address and end date when accepting, types of other Users, reading a logo without managing the Group, the longest side, separate limits for callsign and address, capitals in an address, the order of frequencies, the callsign as typed, the check of the website.
- Pages: 11 rules. 8 were noticed; the other 3 are finding 6.

**Access and privacy**
- Every new endpoint checks the login in its service. Read in the code and tests: guest, other User, Admin, deleted Group, suspended account, and an Admin acting as a User, whose changes are recorded.
- An invitation follows the present address of the account. After a change of address the old one no longer works (temporary test). Accounts exist only after their address is confirmed.
- By email, NCM never looks up an account, and the email is sent in the background. Answer and work are the same.
- The log of a new Group has only IDs. No address of a request holds a name, callsign or email address.

**Logo**
- PNG files with 4 GB packed into hidden text or a color profile, in 4 MB: done in 2 ms, nothing is unpacked. PNG with 25 megapixels and 16 bits, also interlaced: about 0.4 seconds.
- A waiting upload holds no database connection. Errors release the next one.
- The logo is always a PNG made by NCM, with `nosniff` and `no-store` (headers read on the local stack for a refused request; the settings are the same for a logo).

**nginx**
- nginx compares the decoded path, so `group%73` and `%6cogo` match the new locations too (by its rules; I didn't measure their limits). NCM refuses `//groups` and `;x` (400) and doesn't know capitals (404). Spring doesn't match `/groups/` with the slash at the end; as a guest I only got 401 there. The security headers are there on the new locations, and the other limits are unchanged.

**Way back after the login**
- It is kept in the history entry, not in the address, and only pages that need a User's login set it. `//groups`, `///account`, `/\groups` and `/%2Fgroups` match no page, so they lead nowhere. Pages of emailed links aren't among them, and their secret is gone from the address before the router starts. The Admin login ignores it.

**Dialog and pages**
- Back button while the Group is being created, with success and with failure afterwards: nothing is lost or created twice.
- `routes.test.tsx`: only the loading beforehand is new. No check and no waiting time was changed.
- Screenshots: the filled dialog and My Groups at 1280 pixels (Day), the question at 375 (Day), the errors, the second step and My Groups at 320 (Night). Nothing sticks out, and the texts are readable.
- Sizes of classes, components and methods, thin controllers, emails after the commit, tokens only in the CSS: as the rules ask.

## Not checked
- The complete `./mvnw verify`, `npm run e2e` and `npm run e2e:setup`: this commit changes only documents. I ran only the tests named above.
- Real emails, a real phone photo, a screen reader, Firefox and Safari.
- The other screenshots.
- How long the slowest allowed JPG with many details takes. It may be longer than the 5.6 seconds in finding 1.
