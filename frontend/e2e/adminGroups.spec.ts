import { expect, test } from '@playwright/test';
import { collectBrowserErrors } from './browserErrors';
import { expectToFitAPhone } from './fitsAPhone';

const LONG_NAME = 'Example County SKYWARN and Emergency Communications Volunteers';
const GROUP_ID = '0b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11';

const pageOf = (content: object[]) => ({
  content,
  page: { number: 0, size: 20, totalElements: content.length, totalPages: 1 },
});

/** The portal needs a login, so these answers are made up. `empty-stack` tests it with real ones. */
const ANSWERS = {
  session: {
    visitor: 'ADMIN',
    owedStep: 'NONE',
    secondStepMethods: [],
    areEmailCodesBlocked: false,
  },
  'admin/system-errors/search**': pageOf([]),
  'admin/groups/search**': pageOf([
    {
      id: GROUP_ID,
      name: LONG_NAME,
      callsign: 'N0AAA',
      groupType: 'Example type',
      dateAdded: '2026-12-31T18:00:00Z',
      activeManagerCount: 2,
      isDeleted: false,
    },
    {
      id: 'deleted',
      name: 'Old Club',
      callsign: 'N0BBB',
      groupType: 'Club',
      dateAdded: '2026-12-30T18:00:00Z',
      activeManagerCount: 0,
      isDeleted: true,
    },
  ]),
  'admin/groups/used-group-types': ['Club', LONG_NAME.slice(0, 50)],
};

test.beforeEach(async ({ page }) => {
  for (const [path, json] of Object.entries(ANSWERS)) {
    await page.route(`**/api/v1/${path}`, (route) => route.fulfill({ json }));
  }
});

test('A37_AC1_AC7_theListOfGroupsFitsAPhoneInDayAndNightModeWithoutErrors', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto('/admin/groups');
  await expect(page.getByRole('heading', { level: 1, name: 'Groups' })).toBeVisible();
  await expect(page.getByText('Old Club')).toBeVisible();

  await expectToFitAPhone(page);

  expect(errors).toEqual([]);
});
