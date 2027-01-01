import { expect, type Page, test } from '@playwright/test';
import { collectBrowserErrors } from './browserErrors';
import { expectToFitAPhone } from './fitsAPhone';

const LONG_NAME = 'Example County SKYWARN and Emergency Communications Volunteers';
const GROUP = { id: 'made-up', name: LONG_NAME, callsign: 'N0AAA', hasLogo: false };
const INVITATION = {
  id: 'made-up',
  groupName: LONG_NAME,
  groupCallsign: 'N0AAA',
  expiresAt: '2031-05-05T05:05:05Z',
};

/** The page needs a login, so these answers are made up. `empty-stack` tests it with real ones. */
const ANSWERS = {
  session: {
    visitor: 'USER',
    owedStep: 'NONE',
    secondStepMethods: [],
    areEmailCodesBlocked: false,
  },
  account: { email: 'user@example.com', isDarkMode: false },
  'account/group-invitations': [INVITATION],
  groups: [GROUP],
  'group-types': [{ id: 'made-up', name: 'Example type', isDefault: true }],
  bands: [{ id: 'made-up', name: '2 m', isDefault: true }],
};

test.beforeEach(async ({ page }) => {
  for (const [path, json] of Object.entries(ANSWERS)) {
    await page.route(`**/api/v1/${path}`, (route) => route.fulfill({ json }));
  }
  // Night mode is saved in the account, and the answer is the changed account.
  await page.route('**/api/v1/account/preferences', (route) =>
    route.fulfill({ json: { ...ANSWERS.account, ...(route.request().postDataJSON() as object) } }),
  );
});

const dialogOf = (page: Page) => page.getByRole('dialog', { name: 'Create a Group' });

test('A32_AC2_AC11_myGroupsFitsAPhoneInDayAndNightModeWithoutErrors', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.goto('/groups');
  await expect(page.getByRole('heading', { name: LONG_NAME })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Invitations' })).toBeVisible();

  await expectToFitAPhone(page);

  expect(errors).toEqual([]);
});

test('A32_AC3_theDialogOpensByItsAddressAndFitsAPhone', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.setViewportSize({ width: 320, height: 640 });
  await page.goto('/groups?create-group');
  await page.reload();
  const dialog = dialogOf(page);
  await dialog.getByRole('button', { name: 'Add Frequency' }).click();
  await dialog.getByRole('button', { name: 'Add Manager' }).click();
  await dialog.getByLabel('Website').fill('example.org');
  await dialog.getByRole('button', { name: 'Create Group' }).click();
  await expect(dialog.getByText('Enter the name of the Group.')).toBeVisible();

  for (const theme of ['day', 'night']) {
    await page.evaluate((mode) => {
      document.documentElement.setAttribute('data-theme', mode);
    }, theme);
    const tooWide = await dialog.evaluate(
      ({ scrollWidth, clientWidth }) => scrollWidth - clientWidth,
    );
    expect(tooWide, theme).toBeLessThanOrEqual(0);
  }
  expect(errors).toEqual([]);
});

test('A32_AC3_theDialogWorksByKeyboardAndAsksBeforeWhatWasTypedIsLost', async ({ page }) => {
  await page.goto('/groups');
  const button = page.getByRole('button', { name: 'Create New Group' });
  const question = page.getByRole('dialog', { name: 'Close without creating the Group?' });
  await button.focus();
  await page.keyboard.press('Enter');
  await expect(page).toHaveURL('/groups?create-group');
  await expect(dialogOf(page).getByLabel('Group name')).toBeFocused();
  await page.keyboard.type('Example');

  await page.goBack();
  await expect(question).toBeVisible();
  await page.keyboard.press('Escape');
  await expect(question).toBeHidden();
  await expect(page).toHaveURL('/groups?create-group');
  await expect(dialogOf(page).getByLabel('Group name')).toHaveValue('Example');
  await expect(dialogOf(page).getByLabel('Group name')).toBeFocused();

  await page.keyboard.press('Escape');
  await question.getByRole('button', { name: 'Close without creating' }).press('Enter');
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page).toHaveURL('/groups');
  await expect(button).toBeFocused();
});
