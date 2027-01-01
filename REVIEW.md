# Review: sprint/A2B.1_2026-12-31 (General UI Development)

**Reviewed:** 2027-01-01, `git diff 1a2e717...c5e6f52`, all files
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/UI.md`, `docs/PRODUCT.md`, decisions 0004 and 0005, spec A2B.1, and the owner's decisions during the sprint

## Verdict
No serious fault, and no sign of invented work. There are 11 findings: 3 medium, 8 low. Finding 3 needs the owner, because it concerns ARCHITECTURE. Unless a finding says otherwise, it was seen in the running stack (rebuilt first) with a browser script.

**After T12 (2027-01-01):** 9 findings are fixed, none was rejected, and 3 and 9 wait for the owner. The outcome is beside each finding.

Paths are below `frontend/src/` unless they start with `docs/`.

## Findings

### 1. Medium: the credit for the icons isn't in the app that visitors get
- **Where:** `components/iconShapes.ts:1-5`
- **Rule:** spec §5, decision 8: Font Awesome Free, CC BY 4.0, "with its credit".
- **What happens:** the credit is a comment in the source. The build removes it. In the nginx container no file contains "fontawesome" or "Fonticons", but the shapes are there. NCM hands out the shapes without the credit that the license asks for.
- **Suggested fix:** make the build keep this comment, or ship a small license file with the site. Check the built files, not the source. Don't add a visible text to a page without asking the owner.
- **Outcome (T12):** fixed in f0345c9. `/licenses.txt` now comes with the site: the credit for the icons and the full license of the font, which had the same gap. Every page names the file in its code (`<link rel="license">`), with no visible text. React, Leaflet and the other libraries have the same gap, but it is older; it is a point for the owner in PROGRESS.md.

### 2. Medium: placeholder text is too dark in Night mode
- **Where:** `components/TextField.module.css:1-10` has no color for `::placeholder`, so the browser's own gray `#757575` is used in both modes.
- **Rule:** AC13 "enough contrast"; 4.5:1 in `docs/UI.md` §7. `tokens.test.ts` can't notice it, because the color isn't a token.
- **What happens:** "Type your callsign to close this net" in `?close` has 3.6:1 in Night mode. The fields of Station Check-In and the terminal have 3.1:1 in Night mode and 3.9:1 in Day mode. They are disabled, and WCAG exempts that, but the placeholder is the only visible name of these fields. The callsign fields of the sign-in popup have had the same problem since before this sprint.
- **Evidence:** colors read from the page, contrast calculated.
- **Suggested fix:** `.input::placeholder { color: var(--color-text-muted); opacity: 1; }`. This color is already tested on `surface` and `band`.
- **Outcome (T12):** fixed in cadc1fd, as suggested.

### 3. Medium, needs the owner: ARCHITECTURE contradicts the addresses of dialogs and sections
- **Where:** `docs/ARCHITECTURE.md:294` (§9.2), `docs/UI.md:7` and `docs/UI.md:48-62`
- **What is wrong:** §9.2 says that open dialogs and the selected tab are kept in component state or Zustand. Spec §3.4 and §5 decision 7, UI.md §5 and the code keep them in the address. UI.md also says that ARCHITECTURE wins if the two differ. An agent who follows that builds the dialogs of M.A4 without addresses.
- **Evidence:** read in the documents.
- **Suggested fix:** the code is right. Ask the owner to approve one sentence in §9.2, for example: "A dialog or section that opens without input from the visitor is in the address instead (`docs/UI.md` §5)."
- **Outcome (T12):** left for the owner, nothing changed. It is in PROGRESS.md under "Owner (for review)".

### 4. Low: while an Admin acts as a User, the chosen section's title is hidden on a phone
- **Where:** `features/net-console/hooks/useScrollToSection.ts:20`, with `app/ImpersonationBanner.module.css:2`
- **Rule:** spec §6: choosing a section scrolls to it, so that it is noticed.
- **What happens:** at 375 pixels the banner stays at the top and is 144 pixels high. After choosing Timeline, the title "Net Timeline" is at 18 to 46 pixels, behind the banner. So are the filter buttons and the first lines of the table.
- **Suggested fix:** keep the height of the banner free when scrolling. Or don't keep the banner in place on a phone, but that touches spec A2.7 AC10, so ask first.
- **Outcome (T12):** fixed in cadc1fd. While the banner is there, the browser keeps its height free whenever it scrolls to something, also when Tab moves the focus. The banner looks and behaves as before.

### 5. Low: a dialog name that the page doesn't have blocks "Sign in"
- **Where:** `hooks/useDialogAddress.ts`, `isOpen` and `open`
- **Rule:** AC6: the popup works on any page with the NCM header.
- **What happens:** on `/login?announce`, "Sign in" does nothing. The hook counts `announce` as the first dialog, though the login page has none by that name. Each click makes the address longer (`/login?announce&signin&signin`) and adds a step to the history. The home page's tile uses the same hook. It takes an unusual address, such as one that was edited by hand.
- **Suggested fix:** `open()` takes other dialog names out of the address, because only one dialog can be opened by a click anyway. That keeps the rule "only the first opens" for addresses that someone opens. Add a test.
- **Outcome (T12):** fixed in c8a4094, as suggested.

### 6. Low, security: the secret of an emailed link can stay in the tab's history after a loading error
- **Where:** `app/routes.tsx:16-21`, `hooks/useLinkToken.ts`, `hooks/useDialogAddress.ts`
- **Rule:** spec A2.2 §5 (T15): the token is removed from the address bar and the tab's history at once.
- **What happens:** if the code of the link's page can't be loaded, for example on a bad connection, the error page appears and `useLinkToken` never runs. Since T10 that page has the header. "Sign in" there copies the secret into a second history entry (`/signup/confirm?signin#SECRET`). After "Load again", only that entry is cleaned. The first, `/signup/confirm#SECRET`, was still in the history at the end. The links "Home" and the logo leave it there too. Before this sprint the error page offered only "Load again", which cleaned the only entry.
- **How serious:** low. It needs a loading error, and the secret stays in that browser.
- **Suggested fix:** take the secret out of the address once, when NCM starts and before the router is created, and keep it in memory for `useLinkToken`. No router entry ever holds it then, so the next point disappears too.
- **The instant that T3 reported, without a loading error: not a finding.** The secret is gone in the same moment in which the page first appears. In 4 runs (with and without `?signin`, as a guest and as a User, with a slow session) no call to the history contained it. Browsers never send what follows `#`, so it isn't in nginx's log or in a referrer. The browser's own history, which may be synced, already has the address because the person opened the link. The links can be used only once.
- **Outcome (T12):** fixed in 6a8dc63, as suggested. Confirmed first: the new browser test failed with the secret in the history. Two things to know. After a loading error, "Load again" now asks the person to open the link from the email again, because the secret is only in memory; the link is not used up. And one rarer case is left: if a second link is opened in the same tab while the error page is shown, its secret stays in the history as before.

### 7. Low: the clock can show an old time
- **Where:** `features/net-console/hooks/useServerClock.ts:15-33`
- **Rule:** AC7: the time follows NCM's server, also if the computer's clock is wrong.
- **What happens:**
  - The first time shown is from when the page opened, not from when the answer arrived. With an answer that took 5 seconds, the clock first showed 20:51, and about a second later 20:58. It lasts less than a second.
  - If the computer's clock is corrected while the page is visible, the clock is wrong by the same amount: one hour in the test. NCM asks again only when someone returns to the tab (spec §6). A Net Console that stays on the screen for a whole net may not get that.
- **Suggested fix:** set the computer's time again when the difference arrives. In each tick, compare how far `Date.now()` and `performance.now()` have moved, and load the system info again if they differ by more than about 2 seconds.
- **Outcome (T12):** fixed in 58863a1, both parts. After a corrected computer clock, the time is wrong for about a second, until the server has answered.

### 8. Low: two very fast clicks open a dialog twice
- **Where:** `hooks/useDialogAddress.ts`, `open`
- **Rule:** the history has one step per dialog (spec §6, T3).
- **What happens:** if the second click comes before the page is drawn again, the address is added twice. Escape and "Close" then seem to do nothing the first time, and the dialog needs closing twice. Seen with "Announce", "Sign in" and the tile on the home page. With 40 milliseconds or more between the clicks it didn't happen, so it mostly affects a worn mouse button or a very busy computer. `close` has a guard against this, `open` has none.
- **Suggested fix:** the same kind of guard in `open`, with a test that calls it twice in one `act`.
- **Outcome (T12):** fixed in c8a4094, as suggested.

### 9. Low: the header's menu is built by hand
- **Where:** `app/useSiteMenu.ts`, `app/SiteHeader.tsx`
- **Rule:** ARCHITECTURE §9.5: Radix for menus and popovers, "Don't build these behaviors by hand".
- **What happens:** opening, Escape and the focus are NCM's own code. It works, and there is a reason for it: one markup serves both the row and the phone menu. But neither the spec nor PROGRESS records that it departs from the rule.
- **Suggested fix:** keep it, and ask the owner to accept it with a line in the spec's §6. Rebuild it with Radix only if the owner prefers that.
- **Outcome (T12):** left for the owner, nothing changed. It is in PROGRESS.md under "Owner (for review)".

### 10. Low: controls that can't be used show the "busy" mouse pointer
- **Where:** `components/Button.module.css:10-14` (`cursor: progress`)
- **What happens:** the style is from before this sprint, when a disabled button meant that NCM was working. Now "Check In", refresh, filter, column choice, "Add Operator" and "CLOSE NET" are always disabled, and the pointer says to wait.
- **Suggested fix:** `not-allowed` or `default` for `:disabled`, and `progress` only for a busy button (`aria-disabled`).
- **Outcome (T12):** fixed in cadc1fd. A disabled button has the normal pointer. `not-allowed` would be wrong for the older buttons that are disabled while NCM works.

### 11. Low: a Timeline entry without a Station ends with a loose dot on a phone
- **Where:** `components/TableCell.module.css`, `.secondLine ~ .secondLine::before`
- **What happens:** the dot is drawn also if the value is missing: "Actor N0CCC ·". `NetTimelineEntry.stationCallsign` may be missing, but no sample entry shows that. `TableRow` already leaves out the label of a missing value, but not the dot.
- **Evidence:** seen after emptying the cell in the browser.
- **Suggested fix:** no dot for a missing value, and one sample entry without a Station with a test, so that M.A4 inherits it correctly.
- **Outcome (T12):** fixed in cadc1fd, with the sample entry "Announcement sent". The dot is also left out if the first of the two values is missing.

## Checked, no findings
- **Dialog addresses:** Back, Forward, reload, double Escape, two names, and `/account?signin` with its redirect to the login. Signing in from the popup leaves no extra history step, and Forward doesn't open it again.
- **Header:** the closed menu can't be reached by Tab or a screen reader. Focus after Escape and after resizing. At 1231, 1232 and 1300 pixels as a guest, User, Admin and Station with 20 characters. Each kind of visitor is covered by a test.
- **Admin tables after the split:** the code of `ListTable` does the same as before, and its tests are unchanged. Users, Stations and Admins at 1000 and 375 pixels with made-up answers: the newly hidden titles cause no extra scrolling. The log pages showed no rows with my made-up answers, so they were only read.
- **`CompleteListTable`:** sorting in both directions, missing values last, names and roles for screen readers at 375 pixels.
- **Clock:** another time zone, and the `Date` header: nginx writes it, and the answer has `no-store`.
- **Close Net:** the rule, the disabled button and its reason.
- **CSS:** only tokens and class selectors. All target sizes at 320 pixels are at least 44 pixels high, except the logo.
- **Existing tests:** each change was compared with the old version. None is looser.
- **`docs/UI.md`:** covers all of §3.4. The only contradiction is finding 3.
- **Green on this commit:** lint, all Vitest tests, and `npm run e2e` with 33 passed.

## Not checked
- Firefox, Safari, a real phone, a real screen reader, and a computer that really sleeps.
- `./mvnw verify` and `npm run e2e:setup` were not run again. PROGRESS says they passed in T10.
- Visitors other than guests were made up in the browser.
