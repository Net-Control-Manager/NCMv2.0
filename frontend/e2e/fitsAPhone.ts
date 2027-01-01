import { expect, type Page } from '@playwright/test';

/** The width of the smallest phones, and of a page at 400% zoom (WCAG 1.4.10). */
const PHONE = { width: 320, height: 640 };

/** On a phone, Night mode and signing in are in the menu of the NCM header. The admin bar shows both. */
export async function openMenuOnAPhone(page: Page) {
  const nightMode = page.getByRole('switch', { name: 'Night mode' });
  if (await nightMode.isVisible()) return;
  await page.getByRole('banner').getByRole('button', { name: 'Menu' }).click();
  await expect(nightMode).toBeVisible();
}

async function expectNothingAtTheSide(page: Page) {
  const width = await page.evaluate(() => document.documentElement.scrollWidth);
  expect(width, page.url()).toBeLessThanOrEqual(PHONE.width);
}

/** Checks that nothing sticks out at the side, in Day and Night mode (spec A2.1 AC22). */
export async function expectToFitAPhone(page: Page) {
  const normalSize = page.viewportSize();
  await page.setViewportSize(PHONE);
  await expectNothingAtTheSide(page);
  await openMenuOnAPhone(page);
  const nightMode = page.getByRole('switch', { name: 'Night mode' });
  for (let mode = 0; mode < 2; mode += 1) {
    const wasNight = await nightMode.isChecked();
    await nightMode.click();
    await expect(nightMode).toBeChecked({ checked: !wasNight });
    await expectNothingAtTheSide(page);
  }
  if (normalSize) await page.setViewportSize(normalSize);
}
