# UI rules

For everyone who works on NCM's user interface. Read this before you build or change a page.

This file says how NCM's pages are made. `docs/ARCHITECTURE.md` §9 has the technical rules for frontend code, and they aren't repeated here. If this file contradicts ARCHITECTURE or the spec of the feature, those win; tell the owner.

## 1. Site template
- Every page has the NCM header at the top. The **only exception** is the admin portal, which keeps its own bar and menu in the same look.
- Every page works fully on a phone: nothing is missing there, and nothing sticks out at the side at 320 pixels.
- If the content makes that hard, **stop and ask the owner**. Don't decide alone to leave something out on a phone.
- Show what doesn't exist yet with its name and "coming later". It must not be possible to open it: no link, no button.
- Show a control that can't work yet as disabled, and say why, also for screen readers (`aria-describedby`).

## 2. Pages and dialogs
**A page is a top-level feature**, for example:
- Home
- Create a Net
- Net Console
- Manage Groups
- Search for a Net
- Manage Account

**An action within a feature is a dialog**, so that nobody has to change between pages to do something. Do this wherever possible. For example:
- Home
  - Sign In
- Net Console
  - Edit Net Details
  - Modify Net Operators
  - Send Announcement
  - Generate Reports
  - Close Net

## 3. Sections of a page
- If a page has several sections, give a part of it to navigation and show one section at a time in the rest. People shouldn't scroll through many sections. The Net Console is the model: Stations, Timeline, Map, Weather, Net Info.
- Load the data of **all** sections when the page opens, and keep it up to date as long as the page is open. Changing to a section must take no loading time.
- So keep every section in the page and hide the others (`SectionBox` with `isHidden`). Don't remove them, and don't load a section only when it is chosen.

## 4. Loading and saving
- Load and save in the background, without reloading the page, whenever possible.
- Update data live only where the spec of the feature says so, as it will for the Net Console.

## 5. Addresses
Every dialog and section that needs no input from the visitor to open has an address of its own. It opens directly by that address, also after a reload.

| What | Address | Example |
|---|---|---|
| Section | `#name` | `/nets/sample#timeline` |
| Dialog | `?name` | `/nets/sample?announce` |
| Both | `?name#name` | `/nets/sample?announce#timeline` |
| Section with a path of its own, only if the spec gives one | `/name` | `/groups/{id}/managers` |

- **After `?` stand only names, never values.** nginx logs that part of the address. An email address, a callsign, a search text or a token must not be there.
- Dialogs use `?` and not `#`, because a page can then have an open section and an open dialog. Also, pages that open from an emailed link have their secret after `#`, and the sign-in popup can open there too.
- An editor with a page of its own has its own route beside them, such as `/groups/:groupId/templates/:netTemplateId`, with `new` in place of the ID for a new entry. After saving it goes back to the section.
- Sections with paths of their own are one route, such as `/groups/:groupId/:section?`. Otherwise changing the section would load the page again. A name that doesn't exist shows `NotFoundPage`.
- Closing a dialog keeps the section. The Back button closes a dialog and goes back to the section before.
- A dialog that needs something to open, such as the entry to edit, has no address, because an ID must not be there. If it has a form, the Back button must still close only the dialog. `useCloseQuestion` with `hasAddress: false` does this.
- If an address names several dialogs, only the first opens.
- The search, filters, sorting and page of a table are never in the address (decision 0004).

## 6. Tables
| The list | Use |
|---|---|
| Short, and always loaded completely, such as the Stations of one net | `CompleteListTable`: sorted in the browser |
| Has pages, or can grow without limit, such as Users or a log | `ListTable`: sorted, filtered and paged by the server |

- Decisions `0004` and `0005` say why, and how to set up the columns. No feature builds a table of its own.
- On a phone, `CompleteListTable` with `hasCards` shows each row as a card of a few lines. `cardPlace` and `cardLabel` of a column say where its value stands. Put what identifies the row first. Don't cut off names.

## 7. Look
- `design/` shows how pages look. Rebuild a design with NCM's components and tokens; don't copy its CSS, scripts or packages.
- Day and Night mode are both required. **If a design has only Day mode**, choose the Night colors yourself:
  1. Use the existing tokens first. Most of them fit already.
  2. If you need a new color, give it a token with a value for each mode in `app/theme/tokens.css`.
  3. Add each new pair of text and background, or shape and background, to `PAIRS` in `app/theme/tokens.test.ts`. Text needs a contrast of 4.5:1, borders and other shapes 3:1.
  4. Measure text on a picture at its worst point. Put a layer over the picture if needed, as in the banner of the home page.
- Both headers are dark in both modes. They carry `data-theme="night"`, so what is in them uses the Night colors.
- An icon never stands alone: a text or a hidden text beside it says the same. Take new shapes only from Font Awesome Free, unchanged, and keep the credit in the file and in `public/licenses.txt`, which visitors get.
- Names in the UI are those of the glossary in `docs/PRODUCT.md`.

## 8. What to use
Search here before you build something. All paths are below `frontend/src/`.

| Need | Use | File |
|---|---|---|
| **Frame** | | |
| Header of a page | `AppLayout`: put the route below it | `app/routes.tsx` |
| Page in the admin portal | `AdminLayout` (route) and `AdminPage` (title, content) | `app/AdminLayout.tsx`, `components/AdminPage.tsx` |
| Entry in the admin menu | `ADMIN_MENU_SECTIONS` | `app/adminMenuSections.ts` |
| Page that needs a login | `ProtectedRoute` | `app/ProtectedRoute.tsx` |
| Page with a title, and buttons beside it if needed (`actions`, `isWide`) | `Page` | `components/Page.tsx` |
| Who the visitor is | `useSession`, `WithSession` | `hooks/useSession.ts`, `components/WithSession.tsx` |
| Address that doesn't exist, or something the visitor may not know about | `NotFoundPage` | `components/NotFoundPage.tsx` |
| **Parts of a page** | | |
| Box with a centered title, for forms | `Panel` | `components/Panel.tsx` |
| Box with its title in a band, for sections | `SectionBox` | `components/SectionBox.tsx` |
| Links to the sections of a page | `SectionLinks` | `components/SectionLinks.tsx` |
| Show a section that was just chosen, also on a phone | `useScrollToSection` | `hooks/useScrollToSection.ts` |
| Row of large entries with icons | `BarActions` with `BarAction` | `components/BarActions.tsx`, `components/BarAction.tsx` |
| Something that doesn't exist yet | `ComingLater`; for a whole section `ComingLaterSection` | `components/ComingLater.tsx`, `components/ComingLaterSection.tsx` |
| Date and time | `DateTime` (`net` and `netTime`: 24 hours) | `components/DateTime.tsx` |
| Long text with line breaks | `LongText` | `components/LongText.tsx` |
| Short facts side by side, where nothing can be changed | `FactList` | `components/FactList.tsx` |
| Text with bold, italic, headings and lists, as NCM stored it | `RichText`, never raw HTML | `components/RichText.tsx` |
| HTML of an email | `EmailFrame`, never anything else | `components/EmailFrame.tsx` |
| **Dialogs** | | |
| Dialog | `Dialog` (`warningIcon` for serious steps) | `components/Dialog.tsx` |
| Address of a dialog | `useDialogAddress`, with its name in `DIALOG_NAMES` | `hooks/useDialogAddress.ts`, `hooks/dialogNames.ts` |
| Ask before an action | `SensitiveActionButton`, `SensitiveActionDialog` | `components/SensitiveActionButton.tsx`, `components/SensitiveActionDialog.tsx` |
| Action that needs a recent login | `useSensitiveAction` with `RecentLoginDialog` | `hooks/useSensitiveAction.ts`, `components/RecentLoginDialog.tsx` |
| Only ask, and do it after the dialog is closed | `ConfirmDialog` | `components/ConfirmDialog.tsx` |
| Ask before a dialog closes and loses typed text | `LeaveQuestion` with `useCloseQuestion`, on a page with an `UnsavedWorkGuard` | `components/LeaveQuestion.tsx`, `hooks/useCloseQuestion.ts` |
| Create a Group, on any page with an `UnsavedWorkGuard` | `CreateGroupDialog` | `components/CreateGroupDialog.tsx` |
| **Forms** | | |
| Form with rules and error messages | `useSchemaForm` and `Form` | `hooks/useSchemaForm.ts`, `components/Form.tsx` |
| Shared rules for fields | such as `passwordRule` | `lib/formRules.ts` |
| Fields | `TextField`, `TextAreaField`, `CheckboxField` | `components/TextField.tsx`, `components/TextAreaField.tsx`, `components/CheckboxField.tsx` |
| Text with bold, italic, underlined words, headings and lists | `RichTextField`, with `richTextRule` in the schema | `components/RichTextField.tsx`, `lib/richText.ts` |
| Fields with a fixed meaning | `CallsignField`, `EmailField`, `NewPasswordFields`, `CurrentPasswordField` | `components/CallsignField.tsx`, `components/EmailField.tsx`, `components/NewPasswordFields.tsx`, `components/CurrentPasswordField.tsx` |
| List to choose from | `Select`; in a form `SelectField` | `components/Select.tsx`, `components/SelectField.tsx` |
| Say that the choices for a field couldn't be loaded, and load them again | `ChoicesProblem` | `components/ChoicesProblem.tsx` |
| Known entries or any other text | `SuggestionField` | `components/SuggestionField.tsx` |
| Any number of names, chosen or typed, as chips | `ChipsField` | `components/ChipsField.tsx` |
| A list of different texts with a field that adds one | `useTextList` | `hooks/useTextList.ts` |
| Short fields, two in a line | `FieldPairs` | `components/FieldPairs.tsx` |
| Any number of equal rows | `FieldRows` | `components/FieldRows.tsx` |
| A list whose order changes by mouse, touch and keyboard | dnd-kit, as in `CallsignOrder` and `CallsignRow` | `features/groups/components/CallsignOrder.tsx`, `features/groups/components/CallsignRow.tsx` |
| Parts of a Group | `GroupInformationFields`, `GroupCallsignField`, `LogoField`, `FrequencyRows`, `FrequencyFields`, `ManagerRows`, `ManagerField` | `components/GroupInformationFields.tsx`, `components/GroupCallsignField.tsx`, `components/LogoField.tsx`, `components/FrequencyRows.tsx`, `components/FrequencyFields.tsx`, `components/ManagerRows.tsx`, `components/ManagerField.tsx` |
| Rules for the fields of a Group | such as `newGroupSchema` | `lib/groupRules.ts` |
| Warn before unsaved work on a page is lost, if the page has no dialog with a form | `useStayOnPage`, also with `LeaveQuestion` | `hooks/useStayOnPage.ts` |
| The same for a page with several forms or sections, or with a dialog that has a form | `UnsavedWorkGuard` around them, `useUnsavedWork` in each | `components/UnsavedWorkGuard.tsx`, `hooks/useUnsavedWork.ts` |
| Change a Group, then load it again | `useGroupChange` | `hooks/useGroupChange.ts` |
| Ask before an entry of a list is removed, and say what became of it | `useAskedRemoval` with `ActionOutcome` and `ConfirmDialog` | `features/groups/hooks/useAskedRemoval.ts` |
| A table of entries, each created and changed in a dialog (of a Group, or the default ones of NCM). `initialSort` and `removal` change its order and its words for removing | `EntryList`, with `EntryFormDialog` and `useEntrySave` in the dialog | `features/groups/components/EntryList.tsx`, `features/groups/components/EntryFormDialog.tsx`, `features/groups/hooks/useEntrySave.ts` |
| The same table for someone who can only look, with a dialog for each entry | `ShownEntries` | `features/groups/components/ShownEntries.tsx` |
| Use a part of a Group's page for managers and for Admins | `useGroupAccess`, with `AdminGroupAccess` around the page in the portal | `hooks/useGroupAccess.ts`, `features/groups/components/AdminGroupAccess.tsx` |
| Say that an Admin can only look at a part of a Group | `ReadOnlyNotice` | `features/groups/components/ReadOnlyNotice.tsx` |
| Say on the next page what was done, once | `ArrivalMessage` | `features/groups/components/ArrivalMessage.tsx` |
| Form for something that several managers can change | `useVersionedForm` with `ConflictNotice` | `features/groups/hooks/useVersionedForm.ts`, `features/groups/components/ConflictNotice.tsx` |
| Explain that someone else changed it first (409) | `isConflict`, `explainConflict` | `lib/problem.ts` |
| **Buttons and icons** | | |
| Button; `variant="link"` for a name in a table that opens something | `Button` | `components/Button.tsx` |
| Link that looks like a button | `ButtonLink` | `components/ButtonLink.tsx` |
| Buttons side by side | `ButtonRow`; below a form `OtherActions` | `components/ButtonRow.tsx`, `components/OtherActions.tsx` |
| Icon | `Icon`, with its shape in `ICON_SHAPES` | `components/Icon.tsx`, `components/iconShapes.ts` |
| Text only for screen readers | `HiddenText` | `components/HiddenText.tsx` |
| **Messages** | | |
| How things are, or "saved" | `StatusMessage` | `components/StatusMessage.tsx` |
| Error | `ErrorMessage`; in a panel or dialog `PanelError` | `components/ErrorMessage.tsx`, `components/PanelError.tsx` |
| Why a request failed | `ProblemMessage` | `components/ProblemMessage.tsx` |
| What became of an action whose button is gone, with the focus | `ActionOutcome` | `components/ActionOutcome.tsx` |
| **Tables** | | |
| Short, complete list | `CompleteListTable` | `components/CompleteListTable.tsx` |
| Long list | `ListTable` with `useTableState`, `TableSearch`, `TableFilter` | `components/ListTable.tsx`, `hooks/useTableState.ts`, `components/TableSearch.tsx`, `components/TableFilter.tsx` |
| Edit a row in place | `useRowEditor` | `hooks/useRowEditor.ts` |
| Settings of a column | `ColumnMeta` | `lib/tableFeatures.ts` |
| **Look** | | |
| Colors, spaces, sizes | the tokens | `app/theme/tokens.css` |
| Contrast of colors | `PAIRS` | `app/theme/tokens.test.ts` |
| **Tests** | | |
| Render, fill in, click | `renderWithQueryClient`, `fill`, `press` | `testing/renderWithQueryClient.tsx`, `testing/form.ts` |
| Load all pages before tests that open them through the `routes` | `loadPages` | `testing/loadPages.ts` |
| Answers of the API | `answer`, `visitorIs`, `pageOf` | `testing/mockedApi.ts`, `testing/pages.ts` |

Two pages have sections. Follow `features/net-console/components/NetSections.tsx` for addresses with `#`, and `features/groups/components/GroupPage.tsx` for paths.

## 9. Hints
- Import small pictures with `?no-inline`, as in `app/Logo.tsx`. Otherwise Vite puts them into the code, and the browser blocks them.
- NCM's security rules block a preview of a file that someone chose (`blob:`). Show a picture only from its address at NCM, after the upload.
- A page that needs a login sends visitors back to it after the login. `ProtectedRoute` does this.
- A hidden section must not do work that only counts when it is seen. Hide with the `hidden` attribute, so the keyboard and screen readers don't reach it either.
- A page that opens from an emailed link reads its secret with `useLinkToken`, and its address must be in `LINK_PAGES` of `lib/linkToken.ts`. NCM then takes the secret out of the address before anything else can copy it.
- If someone else saved first (409), load what is saved now, keep what was typed, and say what saving again would replace. Send the version that the typing is based on, never just the newest one, or the change of the other person is lost without a word. This counts for a chosen file and for a question such as "Remove the logo?" too: remember the version when the file is chosen or the question opens, because the page may load a newer one meanwhile.
- A form that shows an entry by its name, such as a Group Type or a Band, sends the entry's ID if nobody touched it (`toChosenOrTyped` with what was loaded first). An Admin can rename the entry meanwhile, and the old name would then become a new entry of the User. In a list to choose from, use the ID as the value.
- Group pages exist twice: for managers and in the admin portal. Take the endpoints, the query key and the start of addresses from `useGroupAccess`, and make changes with `useGroupChange`. Then a shared part works in both, asks an Admin for a recent code, and never mixes what an Admin loaded with a User's Groups. An endpoint that Admins don't have isn't in `GroupEndpoints`, so a shared part can't call it by mistake.
- While a form is being saved, its fields are read-only, so nobody types something that is lost when the answer comes. `Field`, `CheckboxField`, `LogoField` and `FieldRows` do this for every form. A new kind of field (an editor, a list to sort) must do the same while `formState.isSubmitting`, and so must each button that changes what is being saved. Never use `disabled` for it, because that takes the focus away.
- Right after `form.reset`, `setValue` changes an array, but its rows aren't drawn again. Put everything into one more `form.reset`, as `useVersionedForm` does. And don't use `useController` in the rows of `FieldRows`: a removed row can come back half empty.
- Rows of a form (`FieldRows`) are added and removed only with the `append` and `remove` of one `useFieldArray`, also if another field adds them, as `useNetFrequencyRows` does. `setValue` with a shorter array leaves the fields of the removed rows in the form, and the next "Remove" mixes them with the others.
- Don't call `form.reset` while a form is being saved, such as when its data is loaded again. It makes the fields writable too early.
- Take a text that a page gets in its history entry (`location.state`) out of there as soon as it is shown, as `ArrivalMessage` does. Otherwise it comes back with the Back button, also for the next person who logs in in the same tab.
- A dialog with a form can stand inside the form of its page: `Form` keeps the two apart.
- A page has only one `useStayOnPage`, because the router supports only one blocker at a time and asks only one of two. So a page with a dialog that uses `useCloseQuestion` needs an `UnsavedWorkGuard` around both, also if the page itself has no unsaved work. The guard has the only blocker. It asks the open dialog first, and the page at the next try. Say with `hasAddress` whether the dialog is open because of its address. Only one dialog with such a question can be open at a time. Tests fail if there are two blockers.
- If a page goes somewhere else after NCM's answer, check first that it is still open, as `NetTemplateEditor` does. Otherwise whoever left meanwhile is brought back.
- While something is dragged, Escape must not close the dialog around it. `useKeepDialogOpen` does this.
- Third-party code in the built pages needs its license text in `public/licenses.txt`. Packages that write a `<style>` element don't work with NCM's security rules; setting `style` on an element does.
- `RichTextField` and `RichText` load the code of the editor (Tiptap) themselves, when they are on the page. Don't import `components/richTextParts.ts` or Tiptap anywhere else, or it comes with pages that don't need it. Turn on other formatting only in `components/richTextExtensions.ts` **and** in `RichTexts` of the backend, which removes what it doesn't know.
- Reading HTML with inline styles through `innerHTML` makes the browser report them as blocked, even if they are never shown. A document of `DOMParser` doesn't, except for `<template>` and `<base>`. `components/pastedHtml.ts` reads pasted HTML there first and renames the styles, so that copies from Word and Google Docs cause no reports.
- Limit the length of a pasted text before anything reads it, as `components/refusedPaste.ts` does. The browser itself needs minutes for some long texts that were made on purpose.
- A test must not wait for code that is loaded late, because the first time can take longer than a test waits. Load it before the tests: pages with `loadPages`, other parts with an `import`, as `components/RichTextField.test.tsx` does.
- `RichTextField` reads its value only when it opens. After a `form.reset` it needs a new `key`.
- If a button turns into another one in the same place, give both a `key`. Otherwise the new one keeps the focus, and a second press of Enter triggers it.
- Something that changes every second, such as a clock, has a component of its own, so that the page around it isn't drawn again.

## 10. Checklist for a new page
**Build**
- [ ] The spec names the page, and the design was looked at.
- [ ] The route is in `app/routes.tsx`, below `AppLayout` or `AdminLayout`, and loaded with `lazy`.
- [ ] It has one `h1`, and its content is in `main`.
- [ ] Links in the header, on the home page or in the admin menu no longer say "coming later".
- [ ] Actions are dialogs. Dialogs and sections have addresses, with names only.
- [ ] Loading, an error, an empty list and "not allowed" are all shown to the visitor.
- [ ] Nothing in section 8 was built a second time. New shared parts are added to section 8.

**Test** (the first two in Vitest, the others with Playwright on the running stack)
- [ ] `app/routes.test.tsx` knows the address and the title.
- [ ] Each dialog and section opens by its address, and closing a dialog keeps the section.
- [ ] Phone: nothing sticks out at 320 pixels, in both modes. Use `expectToFitAPhone` of `frontend/e2e/fitsAPhone.ts`, or add a public page to `PUBLIC_PAGES` in `frontend/e2e/smoke.spec.ts`. Test open dialogs too.
- [ ] Keyboard: everything can be reached and used, the focus is visible, Escape closes a dialog, and the focus returns to where it was.
- [ ] The browser reports no error and no blocked content.
- [ ] Look at screenshots in Day and Night mode, at about 1280, 375 and 320 pixels, and compare them with the design.
