import { randomUUID } from 'node:crypto';
import { expect, type Page } from '@playwright/test';
import { expectToFitAPhone } from '../fitsAPhone';
import { FIRST_ADMIN } from './firstAdmin';
import { rememberCookies, rememberPrivate } from './privateValues';
import { runSql } from './stack';
import {
  choosePassword,
  enterCode,
  newInbox,
  newPassword,
  newPhoneNumber,
  signUp,
  waitForLoginLimit,
} from './steps';
import { readSecret, totpCode } from './totpCode';
import { test } from './test';

const KEYS_PAGE = '/admin/config/keys';
const RECOVERY_CODE = /^([A-Z2-7]{4}-){3}[A-Z2-7]{4}$/;

// Not made by the helpers in steps.ts, which remember their values themselves.
for (const value of Object.values(FIRST_ADMIN)) rememberPrivate(value);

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

/** The email itself is in a frame inside the frame. */
function emailIn(page: Page, frameTitle: string) {
  return page.frameLocator(`iframe[title="${frameTitle}"]`).frameLocator('iframe');
}

/** Finds the User on the page for Users, and opens the dialog with everything an Admin can do. */
async function manageUser(page: Page, email: string) {
  await page.getByLabel('Email address or callsign').fill(email);
  await page.getByRole('button', { name: 'Search' }).click();
  await page.getByRole('button', { name: `Manage ${email}` }).click();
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
  // More than one short test takes: this one goes through most of the admin portal.
  test.setTimeout(90_000);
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
    recoveryCodes = await page.getByRole('main').getByRole('listitem').allTextContents();
    expect(recoveryCodes).toHaveLength(10);
    for (const code of recoveryCodes) expect(rememberPrivate(code)).toMatch(RECOVERY_CODE);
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
    await expect(page).toHaveURL('/admin');
    expect(await adminEndpointStatus(page)).toBe(404);
  });

  await test.step('A2.7 AC19: the dashboard shows what is missing', async () => {
    const attention = page.getByRole('region', { name: 'Needs attention' });
    const missingKeys = attention.getByRole('listitem').filter({ hasText: 'service keys' });
    await expect(missingKeys).toContainText('4');
    await expect(page.getByText('Amateur: not imported yet')).toBeVisible();
    await expectToFitAPhone(page);
    await missingKeys.getByRole('link').click();
    await expect(page).toHaveURL(KEYS_PAGE);
  });

  await test.step('A2.1 AC19: the Admin sets a key, and its value is never shown', async () => {
    await expect(apiKeyPanel(page).getByRole('status')).toHaveText('This key is not set.');
    const value = rememberPrivate(`made-up-${randomUUID()}`);
    await saveApiKey(page, value);
    await expectSavedAndForgotten(page, value);
  });

  await test.step('the Admin sets the sender address, so NCM can send emails', async () => {
    await senderAddressPanel(page).getByLabel('New value').fill('ncm@example.com');
    await senderAddressPanel(page).getByRole('button', { name: 'Save' }).click();
    await expect(senderAddressPanel(page).getByRole('status')).toHaveText(/^Saved\./);
    await rememberCookies(page);
  });

  await test.step('A2.1 AC22: the keys page fits a phone', () => expectToFitAPhone(page));

  await test.step('A2.7 AC1: the menu is beside the page, and on a phone it opens on demand', async () => {
    const menu = page.getByRole('navigation', { name: 'Admin pages' });
    const menuButton = page.getByRole('button', { name: 'Menu' });
    await expect(menu).toBeVisible();
    await expect(menuButton).toBeHidden();

    const normalSize = page.viewportSize();
    await page.setViewportSize({ width: 320, height: 640 });
    await expect(menu).toBeHidden();
    await menuButton.click();
    const dialog = page.getByRole('dialog', { name: 'Menu' });
    await dialog.getByRole('link', { name: 'External Service Keys' }).click();
    await expect(dialog).toBeHidden();
    await expect(page).toHaveURL(KEYS_PAGE);
    if (normalSize) await page.setViewportSize(normalSize);
  });

  await test.step('A2.7 AC2: the Admins are found, and edited in the row with the keyboard', async () => {
    await page.getByRole('link', { name: 'Admin Users' }).click();
    const row = page.getByRole('row').filter({ hasText: FIRST_ADMIN.email });
    await expect(row).toBeVisible();

    await page.getByRole('searchbox', { name: 'Email address or name' }).fill('nobody');
    await page.keyboard.press('Enter');
    await expect(page.getByText('Nothing found.')).toBeVisible();
    await page.getByRole('searchbox', { name: 'Email address or name' }).fill(FIRST_ADMIN.email);
    await page.keyboard.press('Enter');
    await expect(page.getByText('1 entry')).toBeVisible();
    await expect(page).toHaveURL('/admin/config/users');

    const edit = page.getByRole('button', { name: `Edit ${FIRST_ADMIN.email}` });
    await edit.press('Enter');
    await expect(page.getByRole('textbox', { name: 'First name' })).toBeFocused();
    await page.keyboard.type('Edited');
    await expectToFitAPhone(page);
    await page.getByRole('textbox', { name: 'First name' }).press('Enter');
    await expect(page.getByRole('cell', { name: 'Edited' })).toBeVisible();
    await expect(edit).toBeFocused();
    await expectToFitAPhone(page);
  });

  await test.step('A2.7 AC1, AC28: the first Admin is the owner and has an account page', async () => {
    await page.getByRole('link', { name: 'Your account' }).click();
    await page.getByLabel('Last name').fill('Owner');
    await page.getByRole('button', { name: 'Save' }).click();
    await expect(page.getByText('Your changes are saved.')).toBeVisible();
    await expectToFitAPhone(page);

    await page.getByRole('link', { name: 'Admin Users' }).click();
    await expect(page.getByRole('cell', { name: 'Owner' })).toHaveCount(2);
    await expect(page.getByRole('button', { name: /^Remove / })).toHaveCount(0);
  });

  await test.step('A2.7 AC20: the log lines are found and opened', async () => {
    await page.getByRole('link', { name: 'System Activities' }).click();
    await page.getByRole('searchbox', { name: 'Source or text' }).fill('created the first admin');
    await page.keyboard.press('Enter');
    await expect(page.getByText('1 entry')).toBeVisible();
    await expectToFitAPhone(page);

    await page.getByRole('button', { name: 'Open', exact: true }).click();
    const dialog = page.getByRole('dialog', { name: 'Log line' });
    await expect(dialog.getByText('com.ncm.app.service.account.FirstAdminService')).toBeVisible();
    await dialog.getByRole('button', { name: 'Close' }).click();
  });

  await test.step('A2.7 AC22, AC23: an error is in the notifications until it is solved', async () => {
    runSql(`INSERT INTO ncm.system_error (kind, subject, detail, first_at, last_at)
      VALUES ('EMAIL_FAILED', 'made-up-template', 'A made-up reason.', now(), now());`);
    await page.getByRole('link', { name: 'Admin Users' }).click();
    const notifications = page.getByRole('button', { name: /^Notifications, open errors: / });
    await expect(notifications).toHaveAccessibleName(/[1-9]/);
    await notifications.press('Enter');
    const popup = page.getByRole('dialog', { name: 'Notifications' });
    await expect(popup.getByText('made-up-template')).toBeVisible();
    await popup.getByRole('link', { name: 'All errors' }).click();
    await expect(popup).toBeHidden();
    await expect(page).toHaveURL('/admin/logs/error');

    const row = page.getByRole('row').filter({ hasText: 'made-up-template' });
    await expectToFitAPhone(page);
    await row.getByRole('button', { name: 'Mark as solved' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Mark as solved' }).click();
    await expect(row).toBeHidden();
    await page.getByRole('link', { name: 'Admin Users' }).click();
  });

  await test.step('A2.2 AC6, A2.7 AC28: an invited Admin sets up their account and is removed', async () => {
    const inbox = newInbox();
    const password = newPassword();
    await page.getByRole('button', { name: 'Invite an Admin' }).click();
    await page.getByLabel('Email address', { exact: true }).fill(inbox.address);
    await page.getByRole('button', { name: 'Send email' }).click();
    await expect(page.getByText(`An invitation is on its way to ${inbox.address}.`)).toBeVisible();
    const invited = await newVisitor();

    await invited.goto(await inbox.nextLink());
    await expect(invited).toHaveURL('/admin/invitation');
    await choosePassword(invited, password, 'Continue');
    await expect(invited).toHaveURL('/admin/login');
    await expect(invited.getByLabel('New password')).toHaveCount(0);
    await invited.getByLabel('First name').fill('Invited');
    await invited.getByLabel('Last name').fill('Admin');
    const invitedSecret = await readSecret(invited);
    await enterCode(invited, 'Code from your app', totpCode(invitedSecret), 'Finish setup');
    await invited.getByRole('button', { name: 'I saved these codes' }).click();
    await expect(invited).toHaveURL('/admin');

    await invited.getByRole('link', { name: 'Admin Users' }).click();
    await expect(invited.getByText('Only the owner can change this.')).toBeVisible();

    const newAddress = newInbox();
    await page.reload();
    await page.getByRole('button', { name: `Change email address of ${inbox.address}` }).click();
    await page.getByLabel('New email address').fill(newAddress.address);
    await page.getByRole('button', { name: 'Send email' }).click();
    await expect(page.getByRole('dialog')).toBeHidden();
    await invited.goto(await newAddress.nextLink());
    await invited.getByRole('button', { name: 'Confirm new address' }).click();
    await expect(
      invited.getByRole('heading', { name: 'Your email address is changed' }),
    ).toBeVisible();

    await page.reload();
    await page.getByRole('button', { name: `Remove ${newAddress.address}` }).click();
    await page.getByRole('button', { name: 'Remove Admin' }).click();
    await expect(page.getByRole('dialog')).toBeHidden();
    await expect(page.getByRole('cell', { name: newAddress.address })).toHaveCount(0);
    expect(await adminEndpointStatus(invited)).toBe(401);

    await page.getByRole('link', { name: 'Admin Actions' }).click();
    await page.getByLabel('Admin or action').fill(newAddress.address);
    await page.getByRole('button', { name: /Search/ }).click();
    const invitedAdminsActions = page
      .getByRole('row')
      .filter({ hasText: `Invited Admin, ${newAddress.address}` });
    await expect(invitedAdminsActions.filter({ hasText: "Admin's setup completed" })).toBeVisible();
  });

  await test.step('A2.7 AC24: the Admin Actions include the changes to service keys', async () => {
    await page.getByLabel('Admin or action').fill('service key');
    await page.getByRole('button', { name: /Search/ }).click();
    const change = page.getByRole('row').filter({ hasText: 'Service key changed' }).last();
    await expect(change).toContainText(FIRST_ADMIN.email);
    await expectToFitAPhone(page);
    await page.getByRole('link', { name: 'External Service Keys' }).click();
  });

  await test.step('A2.7 AC24, AC27: an email from the log is shown without its secret link', async () => {
    await page.getByRole('link', { name: 'Emails', exact: true }).click();
    await page.getByLabel('To, subject or template').fill('admin-invitation');
    await page.getByRole('button', { name: /Search/ }).click();
    const row = page.getByRole('row').filter({ hasText: 'admin-invitation' });
    await expect(row).toContainText('Sent');
    await expectToFitAPhone(page);

    await row.getByRole('button', { name: 'Open' }).click();
    const link = emailIn(page, 'The email').getByRole('link', {
      name: 'Set up your Admin account',
    });
    await expect(link).toHaveAttribute('href', '[hidden]');
    await page.getByRole('dialog').getByRole('button', { name: 'Close' }).click();
  });

  await test.step('A2.7 AC25: a template is edited beside its preview and saved', async () => {
    await page.getByRole('link', { name: 'Email Templates' }).click();
    await page
      .getByRole('row')
      .filter({ hasText: 'fcc-license-file-old' })
      .getByRole('link', { name: 'Edit' })
      .click();
    const email = emailIn(page, 'Rendered email');
    await expect(email.getByText('January 1, 2026')).toBeVisible();
    await page.getByLabel('HTML').fill('<p style="color: rgb(1, 2, 3)">From {{fileDate}}</p>');
    await expect(email.getByText('From January 1, 2026')).toHaveCSS('color', 'rgb(1, 2, 3)');

    await page.getByRole('link', { name: 'Emails', exact: true }).click();
    await page.getByRole('button', { name: 'Keep editing' }).click();
    await page.getByRole('button', { name: 'Save' }).click();
    await expect(page.getByText('Saved.')).toBeVisible();
    await expectToFitAPhone(page);
    await page.getByRole('link', { name: 'External Service Keys' }).click();
    await expect(page).toHaveURL(KEYS_PAGE);
  });

  await test.step('A2.7 AC4: suspending a User ends their login at once', async () => {
    const inbox = newInbox();
    const user = await newVisitor();
    await waitForLoginLimit();
    await signUp(user, inbox, newPassword());
    await page.getByRole('link', { name: 'Users', exact: true }).click();
    await expect(page).toHaveURL('/admin/users');
    await manageUser(page, inbox.address);
    await page.getByRole('button', { name: 'Suspend' }).click();
    await page
      .getByRole('dialog', { name: 'Suspend this User?' })
      .getByRole('button', { name: 'Suspend' })
      .click();
    await expect(page.getByText(`${inbox.address} is suspended.`)).toBeVisible();
    await expect(page.getByRole('cell', { name: 'Suspended' })).toBeVisible();
    expect((await user.request.get('/api/v1/account')).status()).toBe(401);
    await page.getByRole('button', { name: `Manage ${inbox.address}` }).click();
    await page.getByRole('button', { name: 'End suspension' }).click();
    await page
      .getByRole('dialog', { name: 'End the suspension?' })
      .getByRole('button', { name: 'End suspension' })
      .click();
    await expect(page.getByRole('cell', { name: 'Active' })).toBeVisible();
    await expectToFitAPhone(page);
  });
  expect(browserErrors).toEqual([]);

  await test.step('A2.7 AC9 to AC12: an Admin acts as a User, and the record shows it', async () => {
    const inbox = newInbox();
    const user = await newVisitor();
    await waitForLoginLimit();
    await signUp(user, inbox, newPassword());
    await page.goto('/admin/users');
    await manageUser(page, inbox.address);
    await page.getByRole('button', { name: 'Act as this User' }).click();
    await page
      .getByRole('dialog', { name: 'Act as this User?' })
      .getByRole('button', { name: 'Act as this User' })
      .click();
    const banner = page.getByRole('region', { name: 'Acting as a User' });
    await expect(banner).toContainText(inbox.address);
    expect((await inbox.nextEmail()).subject).toContain('An Admin is using your');
    expect(await adminEndpointStatus(page)).toBe(403);
    await expect(page.getByRole('button', { name: 'Log out' })).toBeHidden();

    await page.getByRole('banner').getByRole('link', { name: 'My Account' }).click();
    await page.getByRole('textbox', { name: 'Phone number' }).fill(newPhoneNumber());
    await page
      .getByRole('region', { name: 'Phone number' })
      .getByRole('button', { name: 'Save' })
      .click();
    await expect(page.getByRole('region', { name: 'Phone number' })).toContainText('saved');
    await expect(page.getByRole('region', { name: 'Password' })).toBeHidden();
    await expectToFitAPhone(page);

    await banner.getByRole('button', { name: 'Stop' }).click();
    await expect(page).toHaveURL('/admin/users');
    await expect(banner).toBeHidden();
    await page.goto('/admin/logs/admin-actions');
    const rows = page.getByRole('table', { name: 'Admin actions' }).getByRole('row');
    await expect(rows.nth(1)).toContainText('Stopped acting as a User');
    await expect(rows.nth(2)).toContainText('Changed while acting as a User');
    await expect(rows.nth(2)).toContainText('Phone number');
    await expect(rows.nth(3)).toContainText('Started to act as a User');
    await expect(rows.nth(3)).toContainText(FIRST_ADMIN.email);
  });
  expect(browserErrors).toEqual([]);

  await test.step('A2.7 AC14, AC16, AC18: an Admin changes a Station and ends its sign-in', async () => {
    const callsign = rememberPrivate('W1ADM');
    const location = rememberPrivate('38.51237, -94.25173');
    // With only a PO box, so that NCM looks up no address.
    runSql(`INSERT INTO ncm.amateur_license
      (fcc_id, callsign, service_code, first_name, last_name, po_box, is_damaged)
      VALUES (4, '${callsign}', 'HA', 'Robin', 'Example', '74124', false)`);
    const stationPage = await newVisitor();
    await stationPage.goto('/');
    await stationPage.getByRole('textbox', { name: 'Your callsign' }).fill(callsign);
    await stationPage.getByRole('button', { name: 'Submit' }).click();
    await expect(stationPage.getByText(callsign)).toBeVisible();

    await page.goto('/admin/stations');
    await page.getByRole('searchbox', { name: 'Callsign or name' }).fill('robin');
    await page.getByRole('button', { name: 'Search' }).click();
    const row = page.getByRole('row').filter({ hasText: callsign });
    await row.getByRole('button', { name: 'Edit names' }).click();
    await page.getByRole('textbox', { name: 'First name' }).fill('Bobby');
    await page.keyboard.press('Enter');
    await expect(row.getByRole('cell', { name: 'Bobby' })).toBeVisible();
    await expect(row.getByRole('cell', { name: 'Missing' })).toBeVisible();

    await row.getByRole('button', { name: 'Manage' }).click();
    await page.getByRole('button', { name: 'Type a location' }).click();
    await page.getByRole('textbox', { name: 'Location' }).fill(location);
    await page.getByRole('button', { name: 'Save location' }).click();
    await expect(page.getByText(`${callsign} has a new location.`)).toBeVisible();
    await expect(row.getByRole('cell', { name: 'Known' })).toBeVisible();

    await page.getByRole('link', { name: 'Callsign sign-ins' }).click();
    await page.getByRole('button', { name: `Revoke a sign-in of ${callsign}` }).click();
    await page.getByRole('button', { name: 'Revoke', exact: true }).click();
    await expect(page.getByText(`A sign-in of ${callsign} is revoked.`)).toBeVisible();
    await stationPage.goto('/');
    await expect(stationPage.getByRole('dialog', { name: 'Welcome to NCM!' })).toBeVisible();
  });

  await test.step('A2.7 AC26: a mistake is explained while typing and is not saved', async () => {
    await page.goto('/admin/config/emails/two-factor-code');
    const email = emailIn(page, 'Rendered email');
    await expect(email.getByText('123456')).toBeVisible();
    const preview = page.getByRole('region', { name: 'Preview' });

    await page.getByLabel('HTML').fill('<p>{{cod}}</p>');
    await expect(preview.getByText('There is no value "cod" at this place.')).toBeVisible();
    await expect(email.getByText('123456')).toBeVisible();
    await page.getByRole('button', { name: 'Save' }).click();
    await expect(page.getByText('There is no value "cod" at this place.')).toHaveCount(2);

    await page.getByRole('link', { name: 'External Service Keys' }).click();
    await page.getByRole('button', { name: 'Leave without saving' }).click();
    await expect(page).toHaveURL(KEYS_PAGE);
  });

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
    const value = rememberPrivate(`made-up-${randomUUID()}`);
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
    await expect(otherPage).toHaveURL('/admin');
    expect(await adminEndpointStatus(otherPage)).toBe(404);
  });

  await test.step('a recovery code works instead', async () => {
    const otherPage = await newVisitor();
    await enterPassword(otherPage, FIRST_ADMIN.newPassword);
    await otherPage.getByRole('button', { name: 'Use a recovery code' }).click();
    await otherPage.getByLabel('Recovery code').fill(recoveryCodes[0] ?? '');
    await otherPage.getByRole('button', { name: 'Continue' }).click();
    await expect(otherPage).toHaveURL('/admin');
  });

  async function newVisitor() {
    const context = await browser.newContext(test.info().project.use);
    return context.newPage();
  }
});
