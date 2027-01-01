# Review: sprint/A3.5_2027-01-01 (Preambles and Closings)

**Reviewed:** 2027-01-01, `git diff develop...7097ce7`
**Against:** `CLAUDE.md`, `docs/ARCHITECTURE.md`, `docs/UI.md`, `docs/decisions/`, spec A3.5 and the sprint plan

## Verdict
All 6 criteria are implemented and have named tests, but AC5 has a gap (finding 1). There are 6 findings: 1 medium, 5 low. I found no way to store or show anything but the allowed formatting, no way to the texts of other Groups, and no silent overwriting. Nothing needs the owner before the fixes.

**After T6 (2027-01-01):** all 6 findings were confirmed and are fixed, none was rejected. The outcome is beside each finding.

Frontend paths are below `frontend/src/`. "Chromium" means the local stack (`https://localhost`) with made-up API answers, so none of its data changed. Everything else ran in a separate clone, which is deleted.

## Findings

### 1. Medium: pasting a screenshot makes the browser report a blocked picture
- **Where:** `components/RichTextEditor.tsx:36` (`editorProps` has no rule for a clipboard without text)
- **Rule:** AC5 ("the browser reports nothing blocked").
- **What happens:** copy a screenshot, so that the clipboard has only a picture, and press Ctrl+V in the editor. The browser reports: `Loading the image 'data:image/png;base64,…' violates … "img-src 'self' …"`. Nothing is added to the text, and the typed text stays.
- **Cause:** if the clipboard has neither text nor HTML, ProseMirror (`capturePaste`) puts a hidden editable box into the real page for 50 ms and lets the browser paste there. So this content gets into the page itself, and only the Content-Security-Policy stops the picture. No outside address was asked for.
- **Evidence:** Chromium, with a real clipboard and real keys: one `securitypolicyviolation` for `img-src`, and the `<img>` was seen in the page. The existing test pastes only HTML.
- **Suggested fix:** in `editorProps`, a `handlePaste` that returns `true` if the clipboard has neither `text/html` nor `text/plain`. From reading ProseMirror, the hidden box is then never made. I didn't try it. Add a browser test with a picture on the real clipboard.
- **Outcome (T6):** fixed in c2297fc. Pasting or dropping is stopped before the editor sees it if the clipboard has no text. This uses the `paste` and `drop` events instead of `handlePaste`, because the limit of finding 3 must come before any reading too. A browser test pastes a picture from a real clipboard. It failed without the fix, with the report above.

### 2. Low: some broken texts sent directly to the API give an error 500
- **Where:** `backend/src/main/java/com/ncm/app/util/RichTexts.java:64`
- **Rule:** AC4; ARCHITECTURE §3.6 and §5.3 (errors).
- **What happens:** jsoup 1.24.1 fails on some texts that are nested deeper than our limit of 100 and have missing or wrong end tags. NCM answers 500 and writes an "Unexpected error" with its stack trace to the log. Nothing is stored, and the text isn't in the log.
- **Examples:** `<template><svg>` 50 times (`ValidationException: Bug: no template insertion mode on stack!`), and with only allowed elements `<ul><h3><p><u><br>` 48 times (`IndexOutOfBoundsException`).
- **How far it reaches:** only managers of a Group, and only with requests made by hand. Lists of up to 149 levels with right end tags, as the editor writes them, never failed.
- **Evidence:** creating and changing both answered 500 on a real test database. The sprint's random test uses at most 25 parts, so it never reaches the depth of 100.
- **Suggested fix:** catch these two exceptions only around the parsing, and refuse the text with a `BusinessRuleException` (422), such as `TEXT_NOT_READABLE`. Don't store it uncleaned, and don't raise the depth limit. Add the two examples as tests, and repeated parts to the random test.
- **Outcome (T6):** fixed in a515591 as suggested. NCM answers 422 `TEXT_NOT_READABLE` ("NCM can't read the formatting of this text. Simplify it."). Only these two exceptions are caught, and only around the parsing. The refusal doesn't carry them along, so their messages don't get into the log.
  - Tests: both examples, for creating and changing, and 20,000 made-up texts of repeated parts. All failed without the fix. In a separate run, 200,000 more such texts caused only these two kinds of exceptions.

### 3. Low: a pasted text made on purpose can freeze the tab
- **Where:** `components/pastedHtml.ts:5` (`START_TAG`)
- **Rule:** AC3; typed text must not get lost.
- **What happens:** for a `<a` that never ends, the pattern reads to the end of the text, and it starts again at the next one. So twice the length takes four times as long.
- **Evidence:** in Chromium, `<a` 20,000 times (40 kB) took 1.4 s, and 50,000 times (100 kB) took 8.7 s. 200 kB didn't finish in the 20 s that were left. A normal text has no such tags. A web page can put this on the clipboard, and whoever pastes it loses what they typed in the open dialog.
- **Suggested fix:** let an unfinished tag or quote end at the end of the text: `/<[a-z](?:"[^"]*(?:"|$)|'[^']*(?:'|$)|[^'">])*(?:>|$)/gi`. In Node, 1 MB of each of three such texts then took at most 5 ms, and a normal 1 MB took 3 ms. I didn't try it in the editor.
- **Outcome (T6):** fixed in c2297fc, in another way than suggested. The patterns are gone: `DOMParser` reads the pasted HTML, so the 200,000 characters of `<a` from the test take a few milliseconds.
  - **The browser's own reading can be slow too.** For `<div>` or `<ul><li>` repeated, twice the length takes four times as long, whatever NCM does. 500,000 characters didn't finish in 12 seconds. So at most 200,000 characters can be pasted or dropped at once, ten times the longest text. More is refused with a message, and the typed text stays.
  - The slowest text that I found within the limit takes about 5 seconds, and most take less than 1 second. So a text made on purpose can still stop the page for some seconds, but not for good.

### 4. Low: two rare forms of pasted HTML still cause reports
- **Where:** `components/pastedHtml.ts:6` (`STYLE_ATTRIBUTE`)
- **Rule:** AC5; `docs/UI.md` §9.
- **What happens:** the pattern wants a space before `style`. Browsers also accept `<p/style="…">` and `<p title="x"style="…">`, and report both as blocked. A `<base href="…">` is reported too (`base-uri`). Nothing is loaded and nothing of it stays.
- **Evidence:** Chromium: three reports, by pasting and by dropping. I don't know a program that copies such HTML.
- **Suggested fix:** `/(?<=[\s"'/])style\s*=/gi`, and remove `<base …>` like the style elements. Together with finding 3.
- **Outcome (T6):** fixed in c2297fc. The browser applies NCM's security rules to a document made with `createHTMLDocument`, as the editor does, but not to one of `DOMParser`. So the HTML is read there first, and the styles are renamed in the elements instead of in the text. However a style is written, it is found.
  - Chromium still reports `<base>`, and styles inside `<template>`. These two tags are renamed in the text first, with one short pattern that can't get slow.
  - Browser tests paste and drop the forms above, and failed without the fix. HTML with 23 outside addresses caused no request and no report.

### 5. Low: a click on the label "Text" does nothing
- **Where:** `components/Field.tsx:38`, `components/RichTextEditor.tsx:40`
- **Rule:** the label of every other field gives the field the focus.
- **What happens:** the `label` names an element that isn't a form field, so the browser ignores the click. For screen readers the name is right (`aria-labelledby`).
- **Evidence:** Chromium: after the click the editor doesn't have the focus.
- **Suggested fix:** give the editor the focus when its label is clicked, in `RichTextField` only, so that `Field` stays as it is for all others.
- **Outcome (T6):** fixed in c2297fc, for `RichTextField` only. `Field` is unchanged. Its test failed without the fix, and it works in Chromium.

### 6. Low: the first test of `AdminLayout.test.tsx` can fail on a busy computer
- **Where:** `app/AdminLayout.test.tsx:29` (`AC1_theTopBarHasEverythingAnAdminNeedsOnEveryPage`), `vitest.setup.ts`
- **Rule:** ARCHITECTURE §10 (tests can be relied on).
- **Is there a real fault?** I found none in the page. The first test also waits until the code of the portal is loaded (`lazy`), and Testing Library waits only 1 second for that. It took about 260 to 370 ms here, and the next tests 15 to 90 ms.
- **Evidence:** with a limit of 120 ms instead of 1 second, this test failed and the other 10 passed. I couldn't make it fail with the normal limit, also not with 60 busy threads beside it. So this cause is likely, not proved.
- **Suggested fix:** `configure({ asyncUtilTimeout: 5000 })` in `vitest.setup.ts`. No check becomes weaker: a page that never appears still fails. Vitest's own limit for a test is 5 seconds too, so raise `testTimeout` a little, or take 4 seconds.
- **Outcome (T6):** fixed in 431a8f7, as in `routes.test.tsx` and not with a longer limit: the code is loaded before the tests start. No check and no time limit changed.
  - **Shown now:** with 1.5 seconds added to the loading of all late code, this test failed, and 10 others in 6 more files: `LogOutButton`, `useLinkToken`, `RichText`, `RichTextField`, `GroupTextsSection` and `StationsPage`. With the fix, all 709 tests passed with the same delay. Whether this was the cause of the earlier failure stays likely, not proved.

## For the owner
No new points. I agree with the recommendations in PROGRESS.md (T1 and T4).

## Tried and found right
- **Cleaning:** 300,000 random texts and 27 chosen ones: SVG, MathML, CDATA, templates, comments, entities, broken tags, NUL characters, half characters, direction signs. Only allowed tags without attributes were left, and cleaning again changed nothing. Creating and changing both use it, and nothing else writes these tables.
- **Time and memory:** the slowest text I found (`<strong><p>` repeated) takes 15 ms when NCM is warm, and 75 ms the first time. 400 of them, 50 at once, took 11 seconds on 8 processors. nginx lets 60 changes a minute through from one address.
- **Pasting and dropping:** HTML with 24 outside addresses (pictures, videos, styles, frames, SVG, fonts of styles, a refresh): not one was asked for, also not for a moment, and no script ran. The same text as if it were in the database: the same result. A dropped picture file changes nothing in the editor.
- **What is stored is what is shown:** 17 pasted texts, saved and opened again: the same look and the same HTML. The server changes one of them, the one with hidden direction characters, as the spec says.
- **Access:** all four endpoints of both kinds answer 404 to a removed manager and another User, 403 to an Admin, and 401 to a guest and a visitor who signed in with a callsign only. Tests cover a deleted Group, mixed IDs, a Preamble's ID used as a Closing, 25 entries with two requests at once, and 409.
- **Logs:** neither names nor texts, also not after 400, 422 and 500.
- **The tests fail when they should:** I broke the code in 15 places, 8 on the server and 7 in the pages. Each time the right tests failed.
- **While saving:** typing, Ctrl+B, Ctrl+Z, Backspace, dropping and the buttons change nothing. Typing works again after a refusal.
- **Roll Calls:** compared line by line with A3.4. They behave the same, and their tests are unchanged and pass.
- **Packages:** 13 approved Tiptap packages and 20 that they bring, all MIT, without install scripts, at least 10 days old. `npm audit` knows only the two old points of "Needs owner" 5. Nothing else in the lock file has a new version.
- **Older tests:** no check is weaker.
- **Screenshots:** 4 of the 30 main ones, in both modes, at 1280 and 320 pixels.

## Not checked
Firefox, Safari, a real phone, a screen reader, typing with an input method such as Japanese, and real copies from Word or Google Docs (only HTML like theirs). I didn't run `./mvnw verify` or the whole browser tests again, because this commit changes documents only.
