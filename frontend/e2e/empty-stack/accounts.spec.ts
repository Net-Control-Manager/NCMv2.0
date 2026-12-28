import { randomBytes, randomUUID } from 'node:crypto';
import { setTimeout as wait } from 'node:timers/promises';
import { expect, type Page, test } from '@playwright/test';
import { FIRST_ADMIN } from './firstAdmin';
import { Inbox } from './inbox';
import { readSecret, totpCode } from './totpCode';

/** nginx allows 20 login and email requests at once, and then one every 2 seconds. */
const TIME_FOR_FOUR_REQUESTS = 8_000;

test.beforeEach(() => wait(TIME_FOR_FOUR_REQUESTS));

function newInbox() {
  return new Inbox(`${randomUUID()}@example.com`);
}

function newPassword() {
  return randomBytes(18).toString('base64');
}

async function askForLink(page: Page, path: string, email: string) {
  await page.goto(path);
  await page.getByLabel('Email address').fill(email);
  await page.getByRole('button', { name: 'Send link' }).click();
  await expect(page.getByRole('heading', { name: 'Check your email' })).toBeVisible();
}

async function choosePassword(page: Page, password: string, buttonName: string) {
  await page.getByLabel('New password', { exact: true }).fill(password);
  await page.getByLabel('Repeat the new password').fill(password);
  await page.getByRole('button', { name: buttonName }).click();
}

/** Ends with the 2FA popup on the screen. */
async function signUp(page: Page, inbox: Inbox, password: string) {
  await askForLink(page, '/signup', inbox.address);
  const link = await inbox.nextLink();
  await page.goto(link);
  await choosePassword(page, password, 'Create account');
  await expect(page.getByRole('dialog', { name: 'Protect your account' })).toBeVisible();
  return link;
}

async function logIn(page: Page, email: string, password: string) {
  await page.getByLabel('Email address').fill(email);
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Log in' }).click();
}

async function enterCode(page: Page, label: string, code: string, buttonName: string) {
  await page.getByLabel(label).fill(code);
  await page.getByRole('button', { name: buttonName }).click();
}

async function expectLoggedInAtHome(page: Page) {
  await expect(page).toHaveURL('/');
  await expect(page.getByRole('button', { name: 'Log out' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Log in' })).toBeHidden();
}

test('AC8_AC9_AC10_AC11_aUserSignsUpWithAnAppAndLogsInWithIt', async ({ page }) => {
  const browserErrors: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error') browserErrors.push(message.text());
  });
  const inbox = newInbox();
  const password = newPassword();

  await page.goto('/');
  await page.getByRole('link', { name: 'Sign up' }).click();
  await expect(page).toHaveURL('/signup');
  await askForLink(page, '/signup', inbox.address);
  const link = await inbox.nextLink();

  await test.step('opening the link hides its token and does not use it up', async () => {
    await page.goto(link);
    await expect(page.getByLabel('New password', { exact: true })).toBeVisible();
    await expect(page).toHaveURL('/signup/confirm');
    await page.goto('/');
    await page.goto(link);
  });

  const secret = await test.step('the popup turns on the app', async () => {
    await choosePassword(page, password, 'Create account');
    await page.getByRole('button', { name: 'Use an authenticator app' }).click();
    const appSecret = await readSecret(page);
    await enterCode(page, 'Code from your app', totpCode(appSecret), 'Turn on');
    await expect(page.getByRole('listitem')).toHaveCount(10);
    await page.getByRole('button', { name: 'I saved these codes' }).click();
    await expectLoggedInAtHome(page);
    return appSecret;
  });

  await test.step('the next login needs the app, and offers no email code', async () => {
    await page.getByRole('button', { name: 'Log out' }).click();
    await page.getByRole('link', { name: 'Log in' }).click();
    await logIn(page, inbox.address, password);
    await expect(page.getByRole('button', { name: 'Use a recovery code' })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Email me a code' })).toBeHidden();
    // The setup used the current code, and each code works once.
    await enterCode(page, 'Code from your app', totpCode(secret, 1), 'Continue');
    await expectLoggedInAtHome(page);
  });
  expect(browserErrors).toEqual([]);

  await test.step('the link works only once', async () => {
    await page.goto(link);
    await choosePassword(page, password, 'Create account');
    await expect(page.getByRole('link', { name: 'Get a new link' })).toBeVisible();
  });
});

test('AC12_AC13_emailCodesStayOnAfterAPasswordReset', async ({ page, browser }) => {
  const inbox = newInbox();
  await signUp(page, inbox, newPassword());

  await test.step('the popup turns on email codes', async () => {
    await page.getByRole('button', { name: 'Get codes by email' }).click();
    await enterCode(page, 'Code from your email', await inbox.nextCode(), 'Turn on');
    await expectLoggedInAtHome(page);
  });

  const password = newPassword();
  const context = await browser.newContext(test.info().project.use);
  const otherPage = await context.newPage();
  await test.step('a reset in another browser ends the login in this one', async () => {
    await otherPage.goto('/login');
    await otherPage.getByRole('link', { name: 'Forgot your password?' }).click();
    await expect(otherPage).toHaveURL('/password-reset');
    await askForLink(otherPage, '/password-reset', inbox.address);
    await otherPage.goto(await inbox.nextLink());
    await expect(otherPage).toHaveURL('/password-reset/confirm');
    await choosePassword(otherPage, password, 'Change password');
    await expect(
      otherPage.getByRole('heading', { name: 'Your password is changed' }),
    ).toBeVisible();

    await page.reload();
    await expect(page.getByRole('link', { name: 'Log in' })).toBeVisible();
  });

  await test.step('the new password still needs a code, sent when asked for', async () => {
    await otherPage.getByRole('link', { name: 'Log in' }).click();
    await logIn(otherPage, inbox.address, password);
    await otherPage.getByRole('button', { name: 'Email me a code' }).click();
    await enterCode(otherPage, 'Code from your email', await inbox.nextCode(), 'Continue');
    await expectLoggedInAtHome(otherPage);
  });
});

test('AC8_AC10_aUserDeclines2faAndASecondSignUpLooksTheSame', async ({ page }) => {
  const inbox = newInbox();
  await signUp(page, inbox, newPassword());

  await page.getByRole('button', { name: 'Not now' }).click();
  await expectLoggedInAtHome(page);

  await askForLink(page, '/signup', inbox.address);
  expect((await inbox.nextEmail()).subject).toBe('You already have a Net Control Manager account');
});

test('AC13_anAdminResetsTheirPasswordAndStillOwesACode', async ({ page }) => {
  const inbox = new Inbox(FIRST_ADMIN.email);
  const password = newPassword();
  await page.goto('/admin/login');
  await page.getByRole('link', { name: 'Forgot your password?' }).click();
  await expect(page).toHaveURL('/admin/password-reset');
  await askForLink(page, '/admin/password-reset', inbox.address);

  await page.goto(await inbox.nextLink());
  await choosePassword(page, password, 'Change password');
  await page.getByRole('link', { name: 'Log in' }).click();

  await expect(page).toHaveURL('/admin/login');
  await logIn(page, inbox.address, password);
  await expect(page.getByLabel('Code from your app')).toBeVisible();
});
