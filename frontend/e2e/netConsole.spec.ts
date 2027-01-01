import { expect, type Page, test } from '@playwright/test';

const PAGE = '/nets/sample';
const SECTIONS = [
  ['Stations', '#stations', 'Active Stations'],
  ['Timeline', '#timeline', 'Net Timeline'],
  ['Map', '#map', 'Net Map'],
  ['Weather', '#weather', 'Weather Conditions'],
  ['Net Info', '#net-info', 'Net Information'],
] as const;

/** Everything that the browser complains about, such as content that our security headers block. */
function collectBrowserErrors(page: Page) {
  const errors: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error') errors.push(message.text());
  });
  page.on('pageerror', (error) => errors.push(error.message));
  return errors;
}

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
