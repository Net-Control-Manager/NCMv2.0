import { expect, test } from '@playwright/test';

test('AC8_showsTheVersion', async ({ page }) => {
  await page.goto('/');

  await expect(page.getByRole('heading', { name: 'NCM', exact: true })).toBeVisible();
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
  await page.goto('/');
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

test('loads without browser errors', async ({ page }) => {
  const errors: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error') errors.push(message.text());
  });
  page.on('pageerror', (error) => errors.push(error.message));

  await page.goto('/');
  await page.getByRole('switch', { name: 'Night mode' }).click();
  await expect(page.getByText(/^Version/)).toBeVisible();

  expect(errors).toEqual([]);
});
