# Spec: A2B.1 - General UI Development

**Status:** Done
**Milestone:** A2B.1
**Last Updated:** 2027-01-01

## 1. Purpose
This milestone sets up the general UIs that NCM is built upon in future milestones.  We are building these UIs now to guide the development process moving forward.  Updates will need to be made to these UIs when the backend development of the respective features arrives.

## 2. Context
- **Depends on:** None
- **Depended on by:** A3 and Beyond
- **Out of scope:** Backend logic

## 3. What must exist at the end of A2B.1
A few basic templates are provided for you, including the CSS and JS behind them.  The CSS should be maintained, but may be refactored into the appropriate templating and variablization that NCMv2.0 is built on.  The JS is provided only to demonstrate to you functionality and may be completely scrapped and redone in accordance with project standards.


### 3.1 NCM Header
The site header can be found in `design/ncm-dashboard-mockup/fragments/siteHeader.html`.  The HTML `<head>` elements are contained in `../dashboard.html`.

### 3.2 NCM Home Page
The home page design is specified in `design/home.html`.  It is a Thymeleaf template from a legacy project, but the body content is being maintained into this new project.

### 3.3 Net Dashboard Page
The net dashboard page is in `design/ncm-dashboard-mockup/dashboard.html`.  It contains numerous fragments that are dynamically loaded.  Where content is not provided, we will handle the content in M.A4 when those features are written.  I believe another agent decided that Datatables.js was not the best solution for this app.  The datatables implementation in the mockup is purely for visual demonstration.

### 3.4 UI Design Documentation
Create documentation (I propose UI.md) that every future agent working on UI will follow.  The following rules should be set:

**Site Template**
- Every page must have the NCM header at the top.
- Every page must be fully mobile-compatible.  Where mobile compatibility will be problematic due to page content, stop and ask the owner for clarification.

**Taxonomy**
Where possible, most actions are performed in modals to prevent users from having to navigate bewteen pages to perform actions.

In general, PAGES contain a top-level "feature".  For example, here are a few of the pages NCM should have:
- Home
- Create a Net
- Net Dashboard
- Manage Groups
- Search for a Net
- Manage Account

Standlone actions within those top-level features should typically be modals.  For example:
- Home
    - Sign In
- Net Dashboard
    - Edit Net Details
    - Modify Net Operators
    - Send Announcement
    - Generate Reports
    - Close Net

**Page Layout**
When there are multiple "sections" of a particular page, it is preferred to have a portion of the page dedicated to navigation, and the various sections are dynamically loaded into the remaining space to prevent users from needing to scroll through many sections.  This behavior is modeled in the net dashboard mockup (Stations, Timeline, Map, Weather, Net Info).

When these fragments contain dynamic data, the data should be preloaded throughout the lifecycle of the page so that when the user navigates to a fragment, there is zero load time since the data is already live in the DOM.

**AJAX**
Whenever possible, it is preferred to use AJAX (or similar) to handle data loading & saving so that page reloads don't occur.  There are some UIs that require live data updates to the user (eg: Net Dashboard)-- in those instances, that functionality will be explicitly defined in the spec of that feature.  Any modals or dynamic layout sections that do not require user input to be injected should be accessible directly through an anchor (`#sectionname`) or parameter (`?sectionname`).

## 4. Acceptance criteria
Approved with the sprint plan (owner, 2026-12-31).

**Site template**
- AC1: Every page outside the admin portal has the NCM header: logo, links, account, Night mode.
- AC2: On a phone the header is the logo and a menu button. The menu works by keyboard, and closes with Escape and after a choice.
- AC3: Pages that don't exist yet are shown as "coming later" and can't be opened.
- AC4: The admin portal keeps its bar and menu, in the new look.
- AC5: The home page has the banner, the four tiles and the version. The fourth tile fits the visitor.
- AC6: `?signin` opens the sign-in popup for a guest on any page with the NCM header.

**Net Console**
- AC7: The page shows the title bar, actions, local and UTC time, check-in, terminal and refresh as designed, and says that its data is made up. The time follows NCM's server, also if the computer's clock is wrong.
- AC8: Its five sections change without loading, stay in the page while hidden, and open directly by address.
- AC9: Its five dialogs open directly by address. Closing one keeps the section.
- AC10: Stations can be sorted by each column, the Timeline by time, without a request.
- AC11: On a phone each Station is a card of 2 to 3 lines.
- AC12: "Close Net" needs the right callsign typed before its button could work. On the sample page it then stays disabled, with the reason shown.

**All**
- AC13: All of it works in Day and Night mode, at 320 pixels width, by keyboard, with enough contrast and no blocked content.
- AC14: `docs/UI.md` holds the rules of §3.4.

## 5. Owner decisions (2026-12-31)
1. The admin portal keeps its own bar, restyled to match. It is the only exception to "every page has the NCM header".
2. Complete, short lists, such as a net's Stations, are sorted in the browser. Long lists stay sorted by the server.
3. On a phone, each Station is a compact card. This may change later.
4. The Net Console's clock follows the time of NCM's server, not the computer's clock and not an outside service.
5. The page is called Net Console. Until M.A4 it is at `/nets/sample` with made-up data, and no page links to it. `sample` stands where the net ID will be.
6. Controls that need a backend are shown, but disabled. Edit, Announce, Reports, Map, Weather and Net Info are placeholders.
7. A section's address is `#timeline`, a dialog's `?announce`, so both work together. Dialogs use `?` because pages opened from email links already use `#` for their secret, and the sign-in popup can open there too. Only names, never values, because nginx logs what follows `?`.
8. Icons are single shapes from Font Awesome Free (CC BY 4.0, with its credit), not a package.
9. The logo is accepted as it is, including its dark colors on the dark header. This is a known issue, handled outside this project.

## 6. Decisions made during build
**Header (T2)**
- The menu button appears below 1232 pixels. Only from that width on does everything fit in one row, also a callsign with 20 characters.
- The header has the colors of Night mode in both modes. Its dialogs keep the mode of the page.
- The page that is open has a line below its name. The design has no mark for it.
- Night mode is a setting, not a choice of a page, so it leaves the menu open. Signing out closes the menu only when it worked, so an error stays readable.
- After Escape or a choice, the focus is on the menu button. Any change of page closes the menu too.
- On an Admin's pages the title stays "Your account". For Users the link and the page are "My Account".

**Addresses of dialogs (T3)**
- `useDialogAddress` opens and closes every dialog that has an address. Opening adds a step to the browser's history, and closing takes it away again. If someone came by the address itself, closing only changes the address.
- The header's "Sign in" uses `?signin` too, so a reload keeps the popup open and Back closes it.
- For someone who isn't a guest, `?signin` opens nothing and disappears from the address. Otherwise the popup would open when they sign out.
- `/account?signin` leads a guest to the login page without the popup, because that page needs a login anyway.

**Home page (T4)**
- The picture of the banner scrolls with the page. In the design it stands still, which iPhones don't support well.
- In Night mode the picture is under a dark layer. At its worst point the text has a contrast of 11:1 in Day mode and 10:1 in Night mode; 4.5:1 is needed.
- The link to Groups.IO is the whole phrase "join our Groups.IO page HERE", because "HERE" alone says nothing to a screen reader. It opens in a new tab, as designed.
- The fourth tile reads "Sign in to NCM" also for a Station signed in with a callsign and for someone who still owes a login step. It then opens the login page, because the popup is for guests only.
- "Sign up" is there for guests only. The login page offers it to everyone else who needs it.
- On a phone the tiles are lower than in the design and below each other.

**Tables of complete lists (T5)**
- A missing value, such as the Time OUT of a Station that is still in the net, is last in both directions.
- Names and callsigns are sorted without regard to capitals.
- A table turns into cards below 54rem of its own width. That is the width at which the admin tables change their layout too. Without cards, nothing changes for them.
- On a phone the titles of the columns stay above the cards as buttons for sorting. The cells keep the order of the columns for screen readers; only their places change.
- Titles of columns without sorting are now hidden on a phone only for the eye. Before, a screen reader didn't get them either. This also helps the admin tables, which look the same.

**Net Console (T6)**
- The clock shows 24 hours, as in the design, and names both times: "local time" and "UTC". While the time isn't known, it shows dashes and says why.
- The server's time comes with the answer that also has NCM's version. NCM keeps only the difference to the computer's clock, worked out when the answer arrives. The browser asks again when someone returns to the page, or when the computer's clock is corrected while the page is open.
- Controls that don't work yet name the notice "Sample data" as their reason, also for screen readers.
- Filter and column choice are only at Stations and Timeline. The design has them at Map, Weather and Net Info too, but there is nothing to filter there yet.
- On a phone the five entries of each group stand in two rows, because five in one row are too narrow for a finger.
- Choosing a section scrolls to it if it is far down in the window, as on a phone. Otherwise nothing seems to happen there.
- Disabled text fields have the gray background of the design, everywhere in NCM.
- The fields use NCM's own font. The design has a typewriter font there.

**Stations and Timeline (T7)**
- Stations show only hours and minutes, so that nine columns have room. The Timeline shows the date and seconds too. Both use 24 hours and the visitor's time zone. For a net that runs past midnight, M.A4 must decide whether the Stations show the date.
- The Timeline has cards on a phone too: time, then Actor and Station, then the remarks.
- A Station's card has three lines, also at 320 pixels, unless the name is very long. Then it has more, because NCM doesn't cut names off. What doesn't fit in the first line starts a new line at the left.
- In tables with cards, the columns stand closer together than in the admin portal. Otherwise nine columns didn't fit beside each other on a small computer.

**Dialogs (T8)**
- All dialogs with an address are in one list, `dialogNames.ts`. If the address names several, only the first opens, also with `?signin`. When it is closed, the next one opens.
- "Close Net" opens with the text of the design. The sample net says which callsign is "yours", because nobody is signed in there. Below the field stands why the button is disabled.
- The rule for the callsign is `isOwnCallsign` in `closeNetRule.ts`, for M.A4. Spaces inside a callsign are not ignored.
- The dark red frame is `#651313` as designed in Day mode, and a lighter red in Night mode, where the dark one can't be seen.
- Opening a dialog takes the names of other dialogs out of the address. Otherwise a name that the page doesn't have would block it.
- "Net Operators" has made-up people instead of the real ones in the design. The roles and the choices of permissions are those of the design.

**Final check (T10)**
- The page for an address that doesn't exist, or that can't be loaded, has the NCM header too. Before, it had only the button "Load again", and no way back to the home page.

**Fixes after the review (T12)**
- `/licenses.txt` has the credit for the icons and the license of the font. Every page names it in its code, and no page shows a link to it.
- NCM takes the secret of an emailed link out of the address when it starts, before anything else can copy it, and keeps it only in memory. If the page then can't be loaded, "Load again" can't bring the secret back, so the person opens the link from the email again. It isn't used up by that.
- While an Admin acts as a User, everything that NCM scrolls to stops below the banner.
- The Timeline has one more made-up entry than the design, "Announcement sent", which names no Station.
