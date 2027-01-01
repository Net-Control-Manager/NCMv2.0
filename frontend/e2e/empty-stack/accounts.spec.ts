import { expect } from '@playwright/test';
import { FIRST_ADMIN } from './firstAdmin';
import { Inbox } from './inbox';
import { compose } from './stack';
import {
  askForLink,
  choosePassword,
  enterCode,
  expectLoggedInAtHome,
  logIn,
  newInbox,
  newPassword,
  signUp,
  waitForLoginLimit,
} from './steps';
import { readSecret, totpCode } from './totpCode';
import { test } from './test';

test.beforeEach(waitForLoginLimit);

test('AC8_AC9_AC10_AC11_aUserSignsUpWithAnAppAndLogsInWithIt', async ({ page }) => {
  const browserErrors: string[] = [];
  page.on('console', (message) => {
    if (message.type() === 'error') browserErrors.push(message.text());
  });
  const inbox = newInbox();
  const password = newPassword();

  await page.goto('/');
  await page.getByRole('button', { name: 'Browse NCM' }).click();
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
    await expect(page.getByRole('main').getByRole('listitem')).toHaveCount(10);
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

test('AC24_afterAPasswordResetTheNextLoginNeedsTheApp', async ({ page }) => {
  // It sends more limited requests than the other tests, so it waits for the limit three times.
  test.slow();
  const inbox = newInbox();
  await signUp(page, inbox, newPassword());
  await page.getByRole('button', { name: 'Use an authenticator app' }).click();
  const secret = await readSecret(page);
  await enterCode(page, 'Code from your app', totpCode(secret), 'Turn on');
  await page.getByRole('button', { name: 'I saved these codes' }).click();
  await page.getByRole('banner').getByRole('link', { name: 'My Account' }).click();
  await page.getByRole('button', { name: 'Turn on email codes' }).click();
  await enterCode(page, 'Code from your email', await inbox.nextCode(), 'Turn on');
  await expect(page.getByRole('heading', { name: 'Codes by email: on' })).toBeVisible();
  await waitForLoginLimit();

  const password = newPassword();
  await askForLink(page, '/password-reset', inbox.address);
  await page.goto(await inbox.nextLink());
  await choosePassword(page, password, 'Change password');
  await expect(page.getByRole('heading', { name: 'Your password is changed' })).toBeVisible();
  await expect(page.locator('body')).not.toContainText('authenticator');

  await test.step('the login explains why it offers no email code', async () => {
    await page.getByRole('link', { name: 'Log in' }).click();
    await logIn(page, inbox.address, password);
    await expect(page.getByText('Your password was reset by email')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Use a recovery code' })).toBeVisible();
    await expect(page.getByRole('button', { name: 'Email me a code' })).toBeHidden();
    // The setup used the current code, and each code works once.
    await enterCode(page, 'Code from your app', totpCode(secret, 1), 'Continue');
    await expectLoggedInAtHome(page);
  });

  await waitForLoginLimit();
  await test.step('the login after that offers email codes again', async () => {
    await page.getByRole('button', { name: 'Log out' }).click();
    await page.goto('/login');
    await logIn(page, inbox.address, password);
    await page.getByRole('button', { name: 'Email me a code' }).click();
    await enterCode(page, 'Code from your email', await inbox.nextCode(), 'Continue');
    await expectLoggedInAtHome(page);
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

test('A21_AC4_aLoginSurvivesARestartOfTheBackend', async ({ page }) => {
  // The backend needs some time to start again.
  test.slow();
  await signUp(page, newInbox(), newPassword());
  await page.getByRole('button', { name: 'Not now' }).click();
  await expectLoggedInAtHome(page);

  compose('restart', 'backend');

  await expect(async () => {
    expect((await page.request.get('/api/v1/account')).status()).toBe(200);
  }).toPass({ timeout: 60_000 });
  await page.reload();
  await expectLoggedInAtHome(page);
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
