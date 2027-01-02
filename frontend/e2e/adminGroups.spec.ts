import { expect, test } from '@playwright/test';
import { collectBrowserErrors } from './browserErrors';
import { expectToFitAPhone } from './fitsAPhone';

const LONG_NAME = 'Example County SKYWARN and Emergency Communications Volunteers';
const GROUP_ID = '0b0e7a52-94a2-4a55-9a4c-2f2f9a5f0b11';

const pageOf = (content: object[]) => ({
  content,
  page: { number: 0, size: 20, totalElements: content.length, totalPages: 1 },
});

const GROUP = `admin/groups/${GROUP_ID}`;
const BAND = { id: 'made-up', name: '2 m', isRemoved: false };

const madeUpText = (name: string) => ({
  id: 'made-up',
  name,
  text: '<h3>Good evening</h3><p>This is <strong>N0AAA</strong>.</p>',
  dateAdded: '2026-12-31T18:00:00Z',
  version: 0,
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
  'admin/default-entries?kind=*': [{ id: 'made-up', name: '2 m', version: 0 }],
  [GROUP]: {
    id: GROUP_ID,
    name: LONG_NAME,
    callsign: 'N0AAA',
    groupType: LONG_NAME.slice(0, 50),
    groupTypeId: 'made-up',
    website: `https://example.org/${'long-address'.repeat(8)}`,
    description: 'We meet on Mondays.',
    frequencies: ['146.520 MHz', LONG_NAME.slice(0, 50)].map((frequency, index) => ({
      id: `made-up-${index.toString()}`,
      bandId: 'made-up',
      bandName: '2 m',
      isBandRemoved: false,
      frequency,
      version: 0,
    })),
    version: 0,
    isDeleted: false,
  },
  [`${GROUP}/managers`]: [
    {
      id: 'made-up',
      callsign: 'N0AAA',
      firstName: 'ROBIN',
      lastName: 'EXAMPLE',
      email: `${'long.address.'.repeat(4)}of.someone@example.com`,
      isSuspended: true,
    },
  ],
  [`${GROUP}/manager-invitations`]: [
    { id: 'made-up', email: 'invited@example.com', expiresAt: '2031-05-05T05:05:05Z' },
  ],
  [`${GROUP}/net-templates`]: [
    {
      id: 'made-up',
      name: LONG_NAME,
      defaultNetName: '{group} on {date}',
      netType: { id: 'made-up', name: 'Weekly', isRemoved: false },
      bands: [BAND],
      frequencies: [{ band: BAND, frequency: '146.520 MHz', backupFrequency: '147.000 MHz' }],
      rollCallId: 'made-up',
      version: 0,
    },
  ],
  [`${GROUP}/roll-calls`]: [
    { id: 'made-up', name: 'Officers', callsigns: ['N0AAA', 'N0BBB'], version: 0 },
  ],
  [`${GROUP}/preambles`]: [madeUpText('Welcome')],
  [`${GROUP}/closings`]: [madeUpText('Goodbye')],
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

const groupPage = (section = '') => `/admin/groups/${GROUP_ID}${section}`;

for (const [section, title] of [
  ['', 'Group Information'],
  ['/managers', 'Group Managers'],
  ['/templates', 'Net Templates'],
  ['/preambles', 'Preambles & Closings'],
  ['/pois', 'POIs'],
] as const) {
  test(`A37_AC2_AC3_${title}_opensByItsAddressAndFitsAPhoneWithoutErrors`, async ({ page }) => {
    const errors = collectBrowserErrors(page);
    await page.goto(groupPage(section));
    await expect(page.getByRole('heading', { level: 1, name: LONG_NAME })).toBeVisible();
    await expect(page.getByRole('region', { name: title, exact: true })).toBeVisible();

    await expectToFitAPhone(page);

    expect(errors).toEqual([]);
  });
}

test('A37_AC3_whatCannotBeChangedOpensByKeyboardOnAPhoneAndTheFocusReturns', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.setViewportSize({ width: 320, height: 640 });
  for (const [section, name] of [
    ['/templates', LONG_NAME],
    ['/templates', 'Officers'],
    ['/preambles', 'Welcome'],
  ] as const) {
    await page.goto(groupPage(section));
    const opener = page.getByRole('button', { name, exact: true });
    await opener.press('Enter');
    const dialog = page.getByRole('dialog', { name });
    await expect(dialog).toBeVisible();
    const tooWide = await dialog.evaluate(
      ({ scrollWidth, clientWidth }) => scrollWidth - clientWidth,
    );
    expect(tooWide, name).toBeLessThanOrEqual(0);

    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
    await expect(opener).toBeFocused();
  }
  expect(errors).toEqual([]);
});

test('A37_AC6_closingTheQuestionForACodeKeepsWhatWasTyped', async ({ page }) => {
  await page.route(`**/api/v1/${GROUP}/names`, (route) =>
    route.fulfill({
      status: 403,
      contentType: 'application/problem+json',
      body: JSON.stringify({ code: 'RECENT_CODE_REQUIRED', detail: 'Enter a code.' }),
    }),
  );
  await page.goto(groupPage());
  await page.getByLabel('Group name').fill('Example Club');
  await page.keyboard.press('Enter');
  await expect(page.getByRole('dialog', { name: "Confirm it's you" })).toBeVisible();

  await page.keyboard.press('Escape');

  await expect(page.getByRole('alert')).toContainText('Nothing is changed');
  await expect(page.getByLabel('Group name')).toHaveValue('Example Club');
  await expect(page.getByLabel('Group name')).toBeFocused();
  await expect(page.getByLabel('Group name')).toBeEditable();
});

for (const [address, title] of [
  ['', 'Group Types'],
  ['#net-types', 'Net Types'],
  ['#bands', 'Bands'],
] as const) {
  test(`A37_AC5_${title}_openByTheirAddressAndFitAPhoneWithoutErrors`, async ({ page }) => {
    const errors = collectBrowserErrors(page);
    await page.goto(`/admin/groups/types${address}`);
    await expect(page.getByRole('region', { name: title, exact: true })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Remove 2 m' })).toBeVisible();

    await expectToFitAPhone(page);

    expect(errors).toEqual([]);
  });
}

test('A37_AC5_theDialogForANewBandWorksByKeyboardAndAsksBeforeTheNameIsLost', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto('/admin/groups/types#bands');
  const button = page.getByRole('button', { name: 'Create New Band' });
  const dialog = page.getByRole('dialog', { name: 'Create a Band' });
  const question = page.getByRole('dialog', { name: 'Close without saving the Band?' });
  await button.press('Enter');
  await expect(page).toHaveURL('/admin/groups/types?new-band#bands');
  await expect(dialog.getByLabel('Name')).toBeFocused();
  await page.keyboard.type('4m');

  await page.keyboard.press('Escape');
  await expect(question).toBeVisible();
  await question.getByRole('button', { name: 'Close without saving' }).click();

  await expect(dialog).toBeHidden();
  await expect(page).toHaveURL('/admin/groups/types#bands');
  await expect(button).toBeFocused();
  expect(errors).toEqual([]);
});
