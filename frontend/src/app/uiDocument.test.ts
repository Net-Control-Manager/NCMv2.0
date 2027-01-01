import { expect, test } from 'vitest';
import uiDocument from '../../../docs/UI.md?raw';

/** Only the names are used: nothing here is loaded. */
const FILES = Object.keys({
  ...import.meta.glob('/src/**/*.{ts,tsx,css}'),
  ...import.meta.glob('/e2e/*.ts'),
});

/** Everything in the document that looks like a file of the frontend, below `frontend/` or `src/`. */
const NAMED_FILES = [...uiDocument.matchAll(/`([\w/.-]+\.(?:ts|tsx|css))`/g)].map(
  ([, path = '']) => (path.startsWith('frontend/') ? path.replace('frontend', '') : `/src/${path}`),
);

test('AC14_everyFileThatTheUiRulesNameExists', () => {
  expect(NAMED_FILES.length).toBeGreaterThan(40);
  expect(NAMED_FILES.filter((path) => !FILES.includes(path))).toEqual([]);
});

test.each([
  'Site template',
  'Pages and dialogs',
  'Sections of a page',
  'Loading and saving',
  'Addresses',
])('AC14_theUiRulesHaveAPartAbout "%s"', (title) => {
  expect(uiDocument).toMatch(new RegExp(`^## \\d+\\. ${title}$`, 'm'));
});
