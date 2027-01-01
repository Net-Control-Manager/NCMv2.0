import { expect, type Page, test } from '@playwright/test';
import { collectBrowserErrors } from './browserErrors';
import { expectToFitAPhone, openMenuOnAPhone } from './fitsAPhone';

const PUBLIC_PAGES = [
  '/',
  '/login',
  '/signup',
  '/signup/confirm#made-up',
  '/password-reset',
  '/password-reset/confirm#made-up',
  '/admin/login',
  '/admin/password-reset',
  '/admin/invitation#made-up',
  '/nets/sample',
  '/nowhere',
];

/** A guest first sees the sign-in popup (spec A2.5 AC13), with the page behind it out of reach. */
async function browseHomePage(page: Page) {
  await page.goto('/');
  await page.getByRole('button', { name: 'Browse NCM' }).click();
}

test('AC8_showsTheVersion', async ({ page }) => {
  await browseHomePage(page);

  await expect(
    page.getByRole('heading', { name: 'Welcome to Net Control Manager 2.0' }),
  ).toBeVisible();
  await expect(page.getByText(/^Version \d+\.\d+\.\d+/)).toBeVisible();
});

test('AC8_httpRedirectsToHttps', async ({ page }) => {
  await page.goto('http://localhost/');

  await expect(page).toHaveURL('https://localhost/');
});

test('AC9_servesHttp2', async ({ page }) => {
  await page.goto('/');

  const protocols = await page.evaluate(() =>
    performance
      .getEntriesByType('navigation')
      .filter((entry) => entry instanceof PerformanceNavigationTiming)
      .map((entry) => entry.nextHopProtocol),
  );

  expect(protocols).toEqual(['h2']);
});

test('AC10_dayNightToggleSwitchesColorsAndIsRemembered', async ({ page }) => {
  await browseHomePage(page);
  const html = page.locator('html');
  const body = page.locator('body');
  await expect(html).toHaveAttribute('data-theme', 'day');
  const dayBackground = await body.evaluate((element) => getComputedStyle(element).backgroundColor);

  await page.getByRole('switch', { name: 'Night mode' }).click();

  await expect(html).toHaveAttribute('data-theme', 'night');
  await expect(body).not.toHaveCSS('background-color', dayBackground);

  await page.reload();
  await expect(html).toHaveAttribute('data-theme', 'night');
});

test('A21_AC22_everyPublicPageFitsAPhoneInDayAndNightMode', async ({ page }) => {
  for (const path of PUBLIC_PAGES) {
    await (path === '/' ? browseHomePage(page) : page.goto(path));
    await expect(page.getByRole('heading', { level: 1 })).toBeVisible();
    await expect(page.getByRole('switch', { name: 'Night mode' })).toBeEnabled();
    await expectToFitAPhone(page);
  }
});

test('A2B1_AC13_everyPublicPageLoadsWithoutBrowserErrors', async ({ page }) => {
  const errors = collectBrowserErrors(page);
  for (const path of PUBLIC_PAGES) {
    await page.goto('about:blank');
    await page.goto(path, { waitUntil: 'networkidle' });
    await expect(
      page.getByRole('switch', { name: 'Night mode', includeHidden: true }),
    ).toBeEnabled();
  }
  expect(errors).toEqual([]);
});

test('A25_AC13_theSignInPopupFitsAPhoneInDayAndNightMode', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 640 });
  await browseHomePage(page);
  for (const theme of ['day', 'night']) {
    await expect(page.locator('html')).toHaveAttribute('data-theme', theme);
    await openMenuOnAPhone(page);
    await page.getByRole('button', { name: 'Sign in', exact: true }).click();
    const popup = page.getByRole('dialog', { name: 'Welcome to NCM!' });
    await popup.getByRole('button', { name: 'About non-ham callsigns' }).click();

    const { scrollWidth, clientWidth } = await popup.evaluate((element) => ({
      scrollWidth: element.scrollWidth,
      clientWidth: element.clientWidth,
    }));
    expect(scrollWidth).toBeLessThanOrEqual(clientWidth);
    for (const option of await popup.getByRole('heading', { level: 3 }).all()) {
      await option.scrollIntoViewIfNeeded();
      await expect(option).toBeInViewport({ ratio: 1 });
    }

    await popup.getByRole('button', { name: 'Close' }).click();
    await openMenuOnAPhone(page);
    await page.getByRole('switch', { name: 'Night mode' }).click();
  }
});

test('A2B1_AC2_theMenuOnAPhoneWorksByKeyboard', async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 640 });
  await page.goto('/login');
  const menuButton = page.getByRole('button', { name: 'Menu' });
  const home = page.getByRole('link', { name: 'Home' });
  await expect(menuButton).toBeVisible();
  await expect(home).toBeHidden();

  await menuButton.focus();
  await page.keyboard.press('Enter');
  await page.keyboard.press('Tab');
  await expect(home).toBeFocused();

  await page.keyboard.press('Escape');
  await expect(home).toBeHidden();
  await expect(menuButton).toBeFocused();

  await page.keyboard.press('Enter');
  await page.getByRole('button', { name: 'Sign in' }).click();
  await page.getByRole('dialog').getByRole('button', { name: 'Close' }).click();
  await expect(menuButton).toBeFocused();
  await expect(home).toBeHidden();
});

test('A2B1_AC6_theAddressOpensTheSignInPopupAndBackClosesIt', async ({ page }) => {
  const popup = page.getByRole('dialog', { name: 'Welcome to NCM!' });
  await page.goto('/login');
  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page).toHaveURL('/login?signin');

  await page.reload();
  await expect(popup).toBeVisible();
  await page.goBack();
  await expect(popup).toBeHidden();
  await expect(page).toHaveURL('/login');

  await page.goto('/password-reset?signin');
  await popup.getByRole('button', { name: 'Close' }).click();
  await expect(popup).toBeHidden();
  await expect(page).toHaveURL('/password-reset');
});

test('A2B1_AC6_noHistoryEntryHoldsTheSecretOfALink', async ({ page }) => {
  await page.goto('/login');
  await page.goto('/signup/confirm?signin#made-up');
  await page.getByRole('dialog').getByRole('button', { name: 'Close' }).click();
  await expect(page).toHaveURL('/signup/confirm');
  await expect(page.getByLabel('New password', { exact: true })).toBeVisible();

  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page).toHaveURL('/signup/confirm?signin');
  await page.goBack();
  await expect(page).toHaveURL('/signup/confirm');
  await page.goBack();
  await expect(page).toHaveURL('/login');
});

test('A2B1_AC6_noHistoryEntryHoldsTheSecretOfALinkAfterALoadingError', async ({ page }) => {
  const addresses = () => page.evaluate(() => window.navigation.entries().map(({ url }) => url));
  await page.route('**/assets/ConfirmSignUpPage-*.js', (route) => route.abort());
  await page.goto('/signup/confirm#made-up');
  await expect(page.getByRole('alert')).toHaveText(/This page could not be loaded/);
  expect((await addresses()).join()).not.toContain('made-up');

  await page.getByRole('button', { name: 'Sign in' }).click();
  await expect(page).toHaveURL('/signup/confirm?signin');
  await page.keyboard.press('Escape');
  await page.getByRole('link', { name: 'Home' }).click();
  await expect(page).toHaveURL('/');

  expect((await addresses()).join()).not.toContain('made-up');
});

test('A2B1_licensesOfTheIconsTheFontDndKitAndTiptapAreDelivered', async ({ page, request }) => {
  await page.goto('/login');
  const address = await page.locator('link[rel="license"]').getAttribute('href');

  const licenses = await request.get(address ?? '');

  expect(licenses.headers()['content-type']).toContain('text/plain');
  const text = await licenses.text();
  expect(text).toContain('Font Awesome Free 7.1.0 by @fontawesome - https://fontawesome.com');
  expect(text).toContain('https://creativecommons.org/licenses/by/4.0/');
  expect(text).toContain('Copyright 2025 Fonticons, Inc.');
  expect(text).toContain('Copyright 2025 The Zalando Sans Project Authors');
  expect(text).toContain('SIL OPEN FONT LICENSE Version 1.1');
  expect(text).toContain('Copyright (c) 2025, Tiptap GmbH');
  expect(text).toContain('Copyright (C) 2015-2017 by Marijn Haverbeke');
  // The mark at the start of the file tells browsers how its letters are written.
  await page.goto(address ?? '');
  await expect(page.getByText('Copyright (c) 2021, Claudéric Demers')).toBeVisible();
});

test('A2B1_AC5_theTileOfTheHomePageOpensTheSignInPopup', async ({ page }) => {
  await browseHomePage(page);
  const tile = page.getByRole('button', { name: 'Sign in to NCM' });

  await tile.click();
  await expect(page).toHaveURL('/?signin');
  await page.getByRole('dialog', { name: 'Welcome to NCM!' }).press('Escape');

  await expect(page).toHaveURL('/');
  await expect(tile).toBeFocused();
});

test('loads without browser errors', async ({ page }) => {
  const errors = collectBrowserErrors(page);

  await browseHomePage(page);
  await page.getByRole('switch', { name: 'Night mode' }).click();
  await expect(page.getByText(/^Version/)).toBeVisible();

  expect(errors).toEqual([]);
});

/** Nobody is logged in, so what nginx lets through is refused by NCM itself (403). */
test('A32_AC7_onlyTheAddressOfALogoTakesFilesOfUpTo5Megabytes', async ({ request }) => {
  const statusOf = async (path: string, megabytes: number) => {
    const answer = await request.put(path, { data: Buffer.alloc(megabytes * 1024 * 1024) });
    return answer.status();
  };
  const group = '/api/v1/groups/00000000-0000-0000-0000-000000000000';

  expect(await statusOf(`${group}/logo`, 5)).toBe(403);
  expect(await statusOf(`${group}/logo`, 6)).toBe(413);
  expect(await statusOf(group, 1)).toBe(403);
  expect(await statusOf(group, 2)).toBe(413);
  expect(await statusOf(`${group}/logo/`, 2)).toBe(413);
  expect(await statusOf('/api/v1/account', 2)).toBe(413);
});
