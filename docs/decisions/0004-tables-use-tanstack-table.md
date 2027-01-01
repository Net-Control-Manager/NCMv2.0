# 0004 — Tables use TanStack Table

**Date:** 2026-12-29  **Status:** accepted (owner)  **Built in:** A2.7, T11
**Extended by:** 0005, for short lists that the browser has completely

## Context
The admin portal, and later the net console, need many tables: sorted, filtered, searched and paged, usable by keyboard and on a phone, with fields and buttons in cells, and with rows that are edited in place. Spec A2.7 asks for one package for all of them.

## Decision
- All tables use the shared component `ListTable` in `frontend/src/components/`, built on `@tanstack/react-table`. It has no look of its own, so our design tokens and accessibility rules apply. No feature uses the package for a table of its own.
- **The API sorts, filters, searches and pages.** The browser only has one page of a list, so it can't do these itself. Of the package we use the columns, the rows and the state of the sorting.
- **An API for a list is a `POST …/search`.** The filters are in the body, because nginx logs the address of every request, and a filter can hold an email address or a callsign. Page and sorting are in the query. The service sorts only by fields on its list (`SortRules`): the order of a password hash, for example, would tell something about it.
- **The state of a table is never in the address of the page**, for the same reason: the browser's history and nginx's log would keep it. It is in `useTableState`, and a reload starts again. This holds for all tables, so nobody has to decide which filter is harmless.
- The search field tells the browser not to remember what was typed.

## How to add a table
1. Backend: a search request (a record with a masked `toString()` if it can hold personal data) and a service method with `SortRules.sortedPage`, or `sortedPageOfColumns` for a query in SQL.
2. Columns: `createColumnHelper<typeof TABLE_FEATURES, Row>()`, outside the component. The ID of a column is the name the API sorts by. `enableSorting: false` for all others. The header is always a text, because a phone shows it in front of each value.
3. Page: `useTableState`, a query with `keepPreviousData`, and `ListTable` with `TableSearch`, `TableFilter` and `rowActions`. For editing in place, `useRowEditor` and an `editField` in the column. Its values don't change when the list is loaded again.

## Version and safety
Version 9.3.1, MIT, exact. It was published on 2026-10-12. The newer ones were at most 9 days old when we chose it. It brings `@tanstack/table-core`, `@tanstack/react-store`, `@tanstack/store` and `use-sync-external-store`. None runs a script when it is installed, npm has no advisory for them, and npm confirmed their signatures and origin. The attack on other `@tanstack` packages in May 2026 (CVE-2026-45321) didn't affect these, according to TanStack. Check the same things before each update.

## Consequences
- A table works only with an API that pages. Short, fixed lists, such as the service keys, need no table.
- Opening a page again, or reloading it, starts with the normal sorting and no filters.
