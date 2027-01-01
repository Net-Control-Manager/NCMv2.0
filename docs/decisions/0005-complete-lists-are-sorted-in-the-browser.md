# 0005 — Complete lists are sorted in the browser

**Date:** 2026-12-31  **Status:** accepted (owner)  **Built in:** A2B.1, T5  **Extends:** 0004

## Context
Decision 0004 lets the API sort every table, because the browser has only one page of a list. The Net Console is different: it shows all Stations and the whole Timeline of one net, and keeps them up to date. NCM has all rows there anyway.

## Decision
- **A short list that the browser has completely is sorted in the browser**, with the shared component `CompleteListTable`.
- All other lists stay with `ListTable`: the API sorts, filters, searches and pages (decision 0004).
- Both show the same table, `SortableTable`. No feature uses TanStack Table for a table of its own.
- The sorting is still never in the address of the page. A reload starts with the normal sorting.

## Which one to use
| The list | Component |
|---|---|
| Is always loaded completely, and can't grow without limit, such as the Stations of one net | `CompleteListTable` |
| Has pages, or can grow without limit, such as Users or a log | `ListTable` |

Never load a long list completely only to sort it in the browser, and never sort a single page there: the order would be wrong.

## Why
- Sorting works at once, also with a slow connection. During a net that matters.
- The server doesn't get a request each time someone sorts.
- New rows from live updates take their right place without loading the list again.

## How to use it
1. Columns as in 0004. The header is always a text. Text is sorted without regard to capitals.
2. For a time, the column's value is a `Date`, with `sortFn: sortFn_datetime`. As text, times could be in the wrong order.
3. A missing value must be `undefined`, not `null`. It is then last in both directions.
4. `hasCards` shows each row as a card on a phone. `cardPlace` and `cardLabel` of a column say where its value stands. Without `hasCards`, a phone shows the same layout as in the admin portal.

## Consequences
- The server must send everything a visitor may see of such a list, and nothing else. Hiding rows or columns in the browser is never a protection.
- A list that becomes too long must move to `ListTable`, with an API that pages.
