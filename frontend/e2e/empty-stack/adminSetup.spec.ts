import { randomUUID } from 'node:crypto';
import { expect, type Page, test } from '@playwright/test';
import { FIRST_ADMIN } from './firstAdmin';
import { readSecret, totpCode } from './totpCode';

const KEYS_PAGE = '/admin/external-service-keys';
const RECOVERY_CODE = /^([A-Z2-7]{4}-){3}[A-Z2-7]{4}$/;

async function enterPassword(page: Page, password: string) {
  await page.goto('/admin/login');
  await page.getByLabel('Email address').fill(FIRST_ADMIN.email);
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Log in' }).click();
}

async function adminEndpointStatus(page: Page) {
  return (await page.request.get('/api/v1/admin/unknown')).status();
}

function senderAddressPanel(page: Page) {
  return page.getByRole('region', { name: 'SMTP2Go sender address' });
}

function apiKeyPanel(page: Page) {
  return page.getByRole('region', { name: 'SMTP2Go API key' });
}

async function saveApiKey(page: Page, value: string) {
  await apiKeyPanel(page).getByLabel('New value').fill(value);
  await apiKeyPanel(page).getByRole('button', { name: 'Save' }).click();
}

async function expectSavedAndForgotten(page: Page, value: string) {
  await expect(apiKeyPanel(page).getByRole('status')).toHaveText(
    /^Saved\. This key is set\. Last changed /,
  );
  await expect(apiKeyPanel(page).getByLabel('New value')).toHaveValue('');
  expect(await page.content()).not.toContain(value);
  const statuses = await page.request.get('/api/v1/admin/external-service-keys');
  expect(await statuses.text()).not.toContain(value);
}

/** One test, because the setup can be done only once and the logins need what it gives. */
test('AC2_AC4_theFirstAdminCompletesTheSetupAndThenLogsInWithACode', async ({ page, browser }) => {
  const browserErrors: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error') browserErrors.push(message.text());
  });

  await test.step('the setup comes first', async () => {
    await enterPassword(page, FIRST_ADMIN.initialPassword);
    await expect(page.getByRole('heading', { name: 'Set up your account' })).toBeVisible();
    await expect(
      page.getByRole('img', { name: 'QR code for your authenticator app' }),
    ).toBeVisible();
    expect(await adminEndpointStatus(page)).toBe(403);
  });

  const secret = await readSecret(page);
  let recoveryCodes: string[] = [];
  await test.step('the setup gives 10 recovery codes', async () => {
    await page.getByLabel('New password', { exact: true }).fill(FIRST_ADMIN.newPassword);
    await page.getByLabel('Repeat the new password').fill(FIRST_ADMIN.newPassword);
    await page.getByLabel('First name').fill('Setup');
    await page.getByLabel('Last name').fill('Test');
    await page.getByLabel('Code from your app').fill(totpCode(secret));
    await page.getByRole('button', { name: 'Finish setup' }).click();

    await expect(page.getByRole('heading', { name: 'Save your recovery codes' })).toBeVisible();
    recoveryCodes = await page.getByRole('listitem').allTextContents();
    expect(recoveryCodes).toHaveLength(10);
    for (const code of recoveryCodes) expect(code).toMatch(RECOVERY_CODE);
  });

  await test.step('a reload asks first, and then the Admin is logged in', async () => {
    const question = page.waitForEvent('dialog');
    const reload = page.evaluate(() => {
      window.location.reload();
    });
    const dialog = await question;
    expect(dialog.type()).toBe('beforeunload');
    await dialog.dismiss();
    await reload;

    await page.getByRole('button', { name: 'I saved these codes' }).click();
    await expect(page).toHaveURL(KEYS_PAGE);
    expect(await adminEndpointStatus(page)).toBe(404);
  });

  await test.step('A2.1 AC19: the Admin sets a key, and its value is never shown', async () => {
    await expect(apiKeyPanel(page).getByRole('status')).toHaveText('This key is not set.');
    const value = `made-up-${randomUUID()}`;
    await saveApiKey(page, value);
    await expectSavedAndForgotten(page, value);
  });

  await test.step('the Admin sets the sender address, so NCM can send emails', async () => {
    await senderAddressPanel(page).getByLabel('New value').fill('ncm@example.com');
    await senderAddressPanel(page).getByRole('button', { name: 'Save' }).click();
    await expect(senderAddressPanel(page).getByRole('status')).toHaveText(/^Saved\./);
  });
  expect(browserErrors).toEqual([]);

  await test.step('A2.1 AC17: without a recent code, the page asks and then saves', async () => {
    // Waiting 10 minutes takes too long, so the first answer is the one the API would give then.
    // The code and the second request are real.
    await page.route(
      '**/api/v1/admin/external-service-keys/SMTP2GO_API_KEY',
      (route) =>
        route.fulfill({
          status: 403,
          contentType: 'application/problem+json',
          body: JSON.stringify({ code: 'RECENT_CODE_REQUIRED', detail: 'Enter a code.' }),
        }),
      { times: 1 },
    );
    const value = `made-up-${randomUUID()}`;
    await saveApiKey(page, value);
    const dialog = page.getByRole('dialog', { name: "Confirm it's you" });
    await dialog.getByRole('button', { name: 'Use a recovery code' }).click();
    await dialog.getByLabel('Recovery code').fill(recoveryCodes[1] ?? '');
    await dialog.getByRole('button', { name: 'Continue' }).click();

    await expect(dialog).toBeHidden();
    await expectSavedAndForgotten(page, value);
  });

  await test.step('the Admin logs out', async () => {
    await page.getByRole('button', { name: 'Log out' }).click();
    await expect(page).toHaveURL('/admin/login');
    await expect(page.getByLabel('Password')).toBeVisible();
    expect(await adminEndpointStatus(page)).toBe(401);
    await page.goto(KEYS_PAGE);
    await expect(page).toHaveURL('/admin/login');
  });

  await test.step('the initial password no longer works', async () => {
    const otherPage = await newVisitor();
    await enterPassword(otherPage, FIRST_ADMIN.initialPassword);
    await expect(otherPage.getByRole('alert')).toHaveText(
      "The email address or password isn't right.",
    );
  });

  await test.step('the next login needs a code from the app', async () => {
    const otherPage = await newVisitor();
    await enterPassword(otherPage, FIRST_ADMIN.newPassword);
    const code = otherPage.getByLabel('Code from your app');
    // Wrong on purpose: no authenticator app shows letters.
    await code.fill('abcdef');
    await otherPage.getByRole('button', { name: 'Continue' }).click();
    await expect(otherPage.getByRole('alert')).toHaveText(
      "This code isn't right, or it was already used.",
    );
    expect(await adminEndpointStatus(otherPage)).toBe(403);

    // The setup used the current code, and each code works once.
    await code.fill(totpCode(secret, 1));
    await otherPage.getByRole('button', { name: 'Continue' }).click();
    await expect(otherPage).toHaveURL(KEYS_PAGE);
    expect(await adminEndpointStatus(otherPage)).toBe(404);
  });

  await test.step('a recovery code works instead', async () => {
    const otherPage = await newVisitor();
    await enterPassword(otherPage, FIRST_ADMIN.newPassword);
    await otherPage.getByRole('button', { name: 'Use a recovery code' }).click();
    await otherPage.getByLabel('Recovery code').fill(recoveryCodes[0] ?? '');
    await otherPage.getByRole('button', { name: 'Continue' }).click();
    await expect(otherPage).toHaveURL(KEYS_PAGE);
  });

  async function newVisitor() {
    const context = await browser.newContext(test.info().project.use);
    return context.newPage();
  }
});
