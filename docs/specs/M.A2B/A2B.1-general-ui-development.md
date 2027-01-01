# Spec: A2B.1 - General UI Development

**Status:** To Do
**Milestone:** A2B.1
**Last Updated:** 2026-12-29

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



