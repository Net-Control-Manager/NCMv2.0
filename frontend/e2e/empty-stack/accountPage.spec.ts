import { expect, type Page } from '@playwright/test';
import { expectToFitAPhone } from '../fitsAPhone';
import type { Inbox } from './inbox';
import {
  askForLink,
  choosePassword,
  enterCode,
  expectLoggedInAt,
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

async function signUpWithout2fa(page: Page, inbox: Inbox, password: string) {
  await signUp(page, inbox, password);
  await page.getByRole('button', { name: 'Not now' }).click();
  await expectLoggedInAtHome(page);
}

async function openAccountPage(page: Page) {
  await page.getByRole('banner').getByRole('link', { name: 'My Account' }).click();
  await expect(page).toHaveURL('/account');
}

test('AC14_aNewPasswordEndsTheLoginsInOtherBrowsers', async ({ page, browser }) => {
  const inbox = newInbox();
  const oldPassword = newPassword();
  const password = newPassword();
  await signUpWithout2fa(page, inbox, oldPassword);
  const otherContext = await browser.newContext(test.info().project.use);
  const otherPage = await otherContext.newPage();
  await otherPage.goto('/login');
  await logIn(otherPage, inbox.address, oldPassword);
  await expectLoggedInAtHome(otherPage);

  await openAccountPage(page);
  await choosePassword(page, password, 'Change password');
  await expect(page.getByText('Your password is changed.')).toBeVisible();

  await page.reload();
  await expect(page.getByRole('heading', { name: 'My Account' })).toBeVisible();
  await otherPage.goto('/account');
  await expect(otherPage).toHaveURL('/login');
  await logIn(otherPage, inbox.address, password);
  await expectLoggedInAt(otherPage, '/account');
});

test('AC15_aNewEmailCountsAfterItsLinkIsConfirmedInALoggedOutBrowser', async ({
  page,
  browser,
}) => {
  const oldInbox = newInbox();
  const newAddress = newInbox();
  const password = newPassword();
  await signUpWithout2fa(page, oldInbox, password);
  await openAccountPage(page);
  await page.getByLabel('New email address').fill(newAddress.address);
  await page.getByRole('button', { name: 'Send link' }).click();
  await expect(page.getByText('Check your email.')).toBeVisible();
  expect((await oldInbox.nextEmail()).text_body).not.toContain(newAddress.address);

  const context = await browser.newContext(test.info().project.use);
  const otherPage = await context.newPage();
  await otherPage.goto('/');
  const link = await newAddress.nextLink();
  const token = link.split('#')[1] ?? '';
  await otherPage.goto(link);
  await logIn(otherPage, oldInbox.address, password);
  await expect(otherPage.getByText(`You are logged in as ${oldInbox.address}`)).toBeVisible();
  await expect(otherPage).toHaveURL('/account/confirm-email');
  const storage = await context.storageState();
  expect(token).not.toBe('');
  expect(JSON.stringify(storage)).not.toContain(token);
  await otherPage.getByRole('button', { name: 'Confirm new address' }).click();
  await expect(otherPage.getByText(`You now log in with ${newAddress.address}.`)).toBeVisible();

  await otherPage.getByRole('button', { name: 'Log out' }).click();
  await otherPage.goto('/login');
  await logIn(otherPage, newAddress.address, password);
  await expectLoggedInAtHome(otherPage);
});

test('AC14_twoMethodsAreOnAtOnceAndTurningTheAppOffLeavesTheOther', async ({ page }) => {
  const inbox = newInbox();
  const password = newPassword();
  await signUpWithout2fa(page, inbox, password);
  await openAccountPage(page);

  await page.getByRole('button', { name: 'Set up an app' }).click();
  await enterCode(page, 'Code from your app', totpCode(await readSecret(page)), 'Turn on');
  await page.getByRole('button', { name: 'I saved these codes' }).click();
  await page.getByRole('button', { name: 'Turn on email codes' }).click();
  await enterCode(page, 'Code from your email', await inbox.nextCode(), 'Turn on');
  await expect(page.getByRole('heading', { name: 'Codes by email: on' })).toBeVisible();
  await expect(page.getByRole('heading', { name: 'Authenticator app: on' })).toBeVisible();
  await test.step('A2.1 AC22: the account page fits a phone', () => expectToFitAPhone(page));

  await page.getByRole('button', { name: 'Turn off app' }).click();
  await page.getByRole('button', { name: 'Turn off', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Authenticator app: off' })).toBeVisible();

  await page.getByRole('button', { name: 'Log out' }).click();
  await expect(page).toHaveURL('/login');
  await logIn(page, inbox.address, password);
  await expect(page.getByLabel('Code from your app')).toBeHidden();
  await page.getByRole('button', { name: 'Email me a code' }).click();
  await enterCode(page, 'Code from your email', await inbox.nextCode(), 'Continue');
  await expectLoggedInAtHome(page);
});

test('AC16_aDeletedAccountCannotBeUsedOrSignedUpForAgain', async ({ page }) => {
  const inbox = newInbox();
  const password = newPassword();
  await signUpWithout2fa(page, inbox, password);
  await openAccountPage(page);

  await page.getByRole('button', { name: 'Delete account' }).click();
  await expect(page.getByRole('dialog')).toContainText('only an Admin can restore the account');
  await page.getByRole('button', { name: 'Delete my account' }).click();

  await expect(page.getByRole('heading', { name: 'Your account is deleted' })).toBeVisible();
  await expect(page.getByRole('button', { name: 'Log out' })).toBeHidden();
  const notice = await inbox.nextEmail();
  expect(notice.subject).toContain('deleted');
  await page.goto('/login');
  await logIn(page, inbox.address, password);
  await expect(page.getByRole('alert')).toContainText("isn't right");
  await askForLink(page, '/signup', inbox.address);
  expect((await inbox.nextEmail()).text_body).not.toContain('/signup/confirm');
});

test('AC18_nightModeFollowsTheUserToASecondBrowserAndStartsWithoutAFlash', async ({
  page,
  browser,
}) => {
  const inbox = newInbox();
  const password = newPassword();
  await signUpWithout2fa(page, inbox, password);
  await page.getByRole('switch', { name: 'Night mode' }).click();
  await expect(page.getByRole('switch', { name: 'Night mode' })).toBeChecked();

  const context = await browser.newContext(test.info().project.use);
  const otherPage = await context.newPage();
  // Every theme that the page has had since it was loaded.
  await otherPage.addInitScript(() => {
    const themes: string[] = [];
    Object.assign(window, { themes });
    new MutationObserver(() => {
      themes.push(document.documentElement.dataset.theme ?? '');
    }).observe(document, { subtree: true, attributeFilter: ['data-theme'] });
  });
  const html = otherPage.locator('html');
  await otherPage.goto('/login');
  await expect(html).toHaveAttribute('data-theme', 'day');
  await logIn(otherPage, inbox.address, password);
  await expect(html).toHaveAttribute('data-theme', 'night');

  await otherPage.reload();
  await expect(otherPage.getByRole('switch', { name: 'Night mode' })).toBeEnabled();
  const themes = await otherPage.evaluate(() => (window as unknown as { themes: string[] }).themes);
  expect(new Set(themes)).toEqual(new Set(['night']));

  await otherPage.getByRole('button', { name: 'Log out' }).click();
  await expect(html).toHaveAttribute('data-theme', 'day');
});
