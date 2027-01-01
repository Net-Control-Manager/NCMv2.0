import { expect, type Page, test } from '@playwright/test';
import { collectBrowserErrors } from './browserErrors';
import { expectToFitAPhone } from './fitsAPhone';

const PAGE = '/nets/sample';
const SECTIONS = [
  ['Stations', '#stations', 'Active Stations'],
  ['Timeline', '#timeline', 'Net Timeline'],
  ['Map', '#map', 'Net Map'],
  ['Weather', '#weather', 'Weather Conditions'],
  ['Net Info', '#net-info', 'Net Information'],
] as const;

function sectionLink(page: Page, name: string) {
  return page.getByRole('navigation', { name: 'Sections of the net' }).getByRole('link', { name });
}

test('A2B1_AC8_eachSectionOpensByItsAddressAlsoAfterAReload', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  for (const [name, hash, title] of SECTIONS) {
    await page.goto('/login');
    await page.goto(PAGE + hash);
    await expect(page.getByRole('heading', { name: title })).toBeVisible();
    await page.reload();
    await expect(page.getByRole('heading', { name: title })).toBeVisible();
    await expect(page.getByRole('heading', { level: 2 })).toHaveCount(3);
    await expect(sectionLink(page, name)).toHaveAttribute('aria-current', 'true');
  }
  expect(errors).toEqual([]);
});

test('A2B1_AC8_changingSectionsWorksByKeyboardAndAsksTheServerNothing', async ({ page }) => {
  await page.goto(PAGE);
  await expect(page.getByRole('timer')).toContainText('UTC');
  await expect(page.getByRole('switch', { name: 'Night mode' })).toBeEnabled();
  await page.waitForLoadState('networkidle');
  const requests: string[] = [];
  page.on('request', (request) => requests.push(request.url()));

  await sectionLink(page, 'Stations').focus();
  for (const [name, hash, title] of SECTIONS.slice(1)) {
    await page.keyboard.press('Tab');
    await expect(sectionLink(page, name)).toBeFocused();
    await page.keyboard.press('Enter');
    await expect(page.getByRole('heading', { name: title })).toBeVisible();
    await expect(page).toHaveURL(PAGE + hash);
  }
  await page.goBack();
  await expect(page.getByRole('heading', { name: 'Weather Conditions' })).toBeVisible();

  expect(requests).toEqual([]);
});

test('A2B1_AC13_everySectionFitsAPhoneInDayAndNightModeWithoutErrors', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  for (const [, hash, title] of SECTIONS) {
    await page.goto('/login');
    await page.goto(PAGE + hash);
    await expect(page.getByRole('heading', { name: title })).toBeVisible();
    await expect(page.getByRole('switch', { name: 'Night mode' })).toBeEnabled();
    await expectToFitAPhone(page);
  }
  expect(errors).toEqual([]);
});

test('A2B1_AC7_theClockFollowsTheServer', async ({ page }) => {
  await page.clock.install({ time: new Date('2031-05-05T05:05:05Z') });
  await page.goto(PAGE);

  const year = new Date().getUTCFullYear().toString();
  await expect(page.getByRole('timer')).toContainText(new RegExp(`${year}-.* UTC`));
});

test('A2B1_AC8_onAPhoneAChosenSectionComesIntoView', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 640 });
  await page.goto(PAGE);
  const title = page.getByRole('heading', { name: 'Net Timeline' });

  await sectionLink(page, 'Timeline').click();

  await expect(title).toBeInViewport();
});

test('A2B1_AC8_onAPhoneTheBannerOfAnAdminDoesNotHideTheChosenSection', async ({ page }) => {
  await page.route('**/api/v1/session', (route) =>
    route.fulfill({
      json: {
        visitor: 'USER',
        owedStep: 'NONE',
        secondStepMethods: [],
        areEmailCodesBlocked: false,
        impersonation: { userEmail: 'user@example.com', secondsLeft: 1_800 },
      },
    }),
  );
  await page.setViewportSize({ width: 375, height: 640 });
  await page.goto(PAGE);
  const banner = page.getByRole('region', { name: 'Acting as a User' });
  await expect(banner).toBeVisible();

  await sectionLink(page, 'Timeline').click();

  const title = page.getByRole('heading', { name: 'Net Timeline' });
  await expect(title).toBeInViewport();
  const { y: bannerTop = NaN, height = NaN } = (await banner.boundingBox()) ?? {};
  expect(bannerTop).toBe(0);
  expect((await title.boundingBox())?.y).toBeGreaterThanOrEqual(height);
});

test('A2B1_AC10_sortingByKeyboardAsksTheServerNothing', async ({ page }) => {
  await page.goto(PAGE);
  await expect(page.getByRole('timer')).toContainText('UTC');
  await expect(page.getByRole('switch', { name: 'Night mode' })).toBeEnabled();
  await page.waitForLoadState('networkidle');
  const requests: string[] = [];
  page.on('request', (request) => requests.push(request.url()));
  const stations = page.getByRole('table', { name: 'Active Stations' });
  await expect(stations.getByRole('row')).toHaveCount(11);

  await stations.getByRole('button', { name: 'Callsign' }).focus();
  await page.keyboard.press('Enter');
  await page.keyboard.press('Enter');

  await expect(stations.getByRole('columnheader', { name: 'Callsign' })).toHaveAttribute(
    'aria-sort',
    'descending',
  );
  await expect(stations.getByRole('row').nth(1)).toContainText('N0KKK');
  await expect(page).toHaveURL(PAGE);
  expect(requests).toEqual([]);
});

test('A2B1_AC11_onAPhoneAStationIsACardOfThreeLines', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  await page.goto(PAGE);
  const stations = page.getByRole('table', { name: 'Active Stations' });
  const card = stations.getByRole('row', { name: /N0GGG/ });
  /** How far down on the card each text stands. */
  const lineOf = async (text: string) =>
    Math.round((await card.getByText(text, { exact: true }).boundingBox())?.y ?? NaN);

  expect(await lineOf('N0GGG')).toBe(await lineOf('Gray'));
  expect(await lineOf('N0GGG')).toBe(await lineOf('Specimen'));
  expect(await lineOf('LSN')).toBeGreaterThan(await lineOf('Gray'));
  expect(await lineOf('LSN')).toBe(await lineOf('ROUTINE'));
  const times = await card.getByRole('time').all();
  expect(times).toHaveLength(2);
  expect((await times[0]?.boundingBox())?.y).toBeGreaterThan(await lineOf('ROUTINE'));
  expect((await times[0]?.boundingBox())?.y).toBe((await times[1]?.boundingBox())?.y);

  await stations.getByRole('button', { name: 'First Name' }).click();
  await expect(stations.getByRole('row').nth(1)).toContainText('Alex');
});

test('A2B1_AC11_aMissingStationLeavesNoDotOnACardOfTheTimeline', async ({ page }) => {
  await page.setViewportSize({ width: 375, height: 800 });
  await page.goto(`${PAGE}#timeline`);
  /** What stands in front of the Station on the card of this entry. */
  const dotOf = (remarks: string) =>
    page
      .getByRole('row', { name: remarks })
      .getByRole('cell')
      .nth(2)
      .evaluate((cell) => getComputedStyle(cell, '::before').content);

  expect(await dotOf('Checked out')).toContain('·');
  expect(await dotOf('Announcement sent')).toBe('none');
});

test('A2B1_AC11_aLongNameOnACardStartsANewLineAtTheLeft', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 800 });
  await page.goto(PAGE);
  const card = page.getByRole('row', { name: /N0KKK/ });

  const callsign = await card.getByText('N0KKK', { exact: true }).boundingBox();
  const lastName = await card.getByText('Longerlastname-Prototype', { exact: true }).boundingBox();

  expect(lastName?.y).toBeGreaterThan(callsign?.y ?? NaN);
  expect(lastName?.x).toBe(callsign?.x);
});

test('A2B1_AC11_everyStationWithANameOfNormalLengthHasThreeLinesOnASmallPhone', async ({
  page,
}) => {
  await page.setViewportSize({ width: 320, height: 800 });
  await page.goto(PAGE);
  const cards = page.getByRole('table', { name: 'Active Stations' }).getByRole('row');
  await expect(cards).toHaveCount(11);

  const heights = await cards.evaluateAll((rows) =>
    rows
      .filter((row) => /N0/.test(row.textContent) && !row.textContent.includes('Longerlastname'))
      .map((row) => row.getBoundingClientRect().height),
  );

  // Three lines of 24 pixels, and the space around them. A fourth line would need 96.
  expect(heights).toHaveLength(9);
  expect(Math.max(...heights)).toBeLessThan(96);
});

test('A2B1_AC13_placeholdersHaveTheColorOfMutedText', async ({ page }) => {
  await page.goto(PAGE);
  for (const theme of ['day', 'night']) {
    await page.evaluate((mode) => {
      document.documentElement.setAttribute('data-theme', mode);
    }, theme);
    const { shown, muted } = await page.getByPlaceholder('Callsign').evaluate((field) => {
      const example = document.createElement('span');
      example.style.color = 'var(--color-text-muted)';
      document.body.append(example);
      const colors = {
        shown: getComputedStyle(field, '::placeholder').color,
        muted: getComputedStyle(example).color,
      };
      example.remove();
      return colors;
    });
    expect(shown, theme).toBe(muted);
  }
});

test('A2B1_AC7_aControlThatCannotBeUsedDoesNotLookBusy', async ({ page }) => {
  await page.goto(PAGE);

  await expect(page.getByRole('button', { name: 'Check In' })).toHaveCSS('cursor', 'default');
});

const DIALOGS = [
  ['?edit', 'Edit Net'],
  ['?announce', 'Create an Announcement'],
  ['?operators', 'Net Operators'],
  ['?reports', 'ICS Reports'],
  ['?close', 'Close This Net?'],
] as const;

test('A2B1_AC9_eachDialogOpensByItsAddressAndFitsAPhone', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  await page.setViewportSize({ width: 320, height: 640 });
  for (const [search, title] of DIALOGS) {
    await page.goto(`${PAGE}${search}#timeline`);
    const dialog = page.getByRole('dialog', { name: title });
    await expect(dialog).toBeVisible();
    await page.reload();
    await expect(dialog).toBeVisible();

    for (const theme of ['day', 'night']) {
      await page.evaluate((mode) => {
        document.documentElement.setAttribute('data-theme', mode);
      }, theme);
      const width = await dialog.evaluate(
        ({ scrollWidth, clientWidth }) => scrollWidth - clientWidth,
      );
      expect(width, title).toBeLessThanOrEqual(0);
      expect(await page.evaluate(() => document.documentElement.scrollWidth)).toBeLessThanOrEqual(
        320,
      );
    }

    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
    await expect(page).toHaveURL(`${PAGE}#timeline`);
    await expect(page.getByRole('heading', { name: 'Net Timeline' })).toBeVisible();
  }
  expect(errors).toEqual([]);
});

test('A2B1_AC9_aDialogWorksByKeyboardAndBackClosesIt', async ({ page }) => {
  await page.goto(`${PAGE}#weather`);
  const button = page.getByRole('button', { name: 'Close', exact: true });
  const dialog = page.getByRole('dialog', { name: 'Close This Net?' });

  await button.focus();
  await page.keyboard.press('Enter');
  await expect(page).toHaveURL(`${PAGE}?close#weather`);
  await expect(dialog.getByRole('textbox')).toBeFocused();
  await page.keyboard.type(' n0aaa');
  await expect(dialog.getByRole('status')).toContainText('The callsign is right');
  await expect(dialog.getByRole('button', { name: 'CLOSE NET' })).toBeDisabled();

  await page.goBack();
  await expect(dialog).toBeHidden();
  await expect(button).toBeFocused();
  await expect(page).toHaveURL(`${PAGE}#weather`);
});
