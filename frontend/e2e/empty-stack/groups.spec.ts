import { join } from 'node:path';
import { expect, type Page } from '@playwright/test';
import { collectBrowserErrors } from '../browserErrors';
import { type Inbox } from './inbox';
import { rememberPrivate } from './privateValues';
import { runSql } from './stack';
import {
  expectLoggedInAt,
  expectLoggedInAtHome,
  logIn,
  newInbox,
  newPassword,
  signUp,
  waitForLoginLimit,
} from './steps';
import { test } from './test';

// The log check then looks for them.
const GROUP_NAME = rememberPrivate('Madeup Valley Radio Club');
const GROUP_CALLSIGN = rememberPrivate('W9ZZZ');
const CLAIMED = rememberPrivate('W8YYY');
const NOT_CLAIMED = rememberPrivate('W8XXX');
const PO_BOX = rememberPrivate('PO Box 74321');
const LOGO = join(import.meta.dirname, '../../src/app/ncmLogo.png');

/** With only a PO box, so that NCM looks up no address. */
test.beforeAll(() => {
  runSql(`INSERT INTO ncm.amateur_license
    (fcc_id, callsign, service_code, first_name, last_name, po_box, is_damaged)
    VALUES (7, '${CLAIMED}', 'HA', 'Robin', 'Example', '74321', false);`);
});

async function signUpWithout2fa(page: Page, inbox: Inbox, password = newPassword()) {
  await waitForLoginLimit();
  await signUp(page, inbox, password);
  await page.getByRole('button', { name: 'Not now' }).click();
  await expectLoggedInAtHome(page);
}

async function claimStation(page: Page) {
  await page.goto('/account');
  await page.getByRole('textbox', { name: 'Your FCC callsign' }).fill(CLAIMED);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('textbox', { name: 'Address on your FCC license' }).fill(PO_BOX);
  await page.getByRole('button', { name: 'Connect Station' }).click();
  await expect(page.getByText(`${CLAIMED} is connected to your account.`)).toBeVisible();
}

const cardOf = (page: Page) =>
  page.getByRole('listitem').filter({ has: page.getByRole('heading', { name: GROUP_NAME }) });

async function addManagers(page: Page, contacts: string[]) {
  for (const contact of contacts) {
    await page.getByRole('button', { name: 'Add Manager' }).click();
    await page.getByLabel('Callsign or email address').last().fill(contact);
  }
}

test('A32_AC2_AC3_AC9_AC10_AC11_aGroupWithALogoAndTwoMoreManagers', async ({ page, browser }) => {
  // Three people sign up, and each waits for the login limit.
  test.setTimeout(120_000);
  const errors = collectBrowserErrors(page);
  const newPage = async () => (await browser.newContext(test.info().project.use)).newPage();
  const claimerInbox = newInbox();
  const invitedInbox = newInbox();
  const invitedPassword = newPassword();
  const claimer = await newPage();
  await signUpWithout2fa(claimer, claimerInbox);
  await claimStation(claimer);
  await signUpWithout2fa(page, newInbox());

  await test.step('the Group is created with its logo and managers', async () => {
    await page.getByRole('link', { name: 'My Groups' }).click();
    await page.getByRole('button', { name: 'Create New Group' }).click();
    await page.getByLabel('Group name').fill(GROUP_NAME);
    await page.getByLabel('Callsign', { exact: true }).fill(GROUP_CALLSIGN);
    await page.getByLabel('Group Type').fill('Made-up type');
    await page.getByLabel('Logo').setInputFiles(LOGO);
    await page.getByRole('button', { name: 'Add Frequency' }).click();
    await page.getByLabel('Band').selectOption({ index: 1 });
    await page.getByLabel('Frequency', { exact: true }).fill('146.520 MHz');
    await addManagers(page, [CLAIMED, NOT_CLAIMED, invitedInbox.address]);
    await page.getByRole('button', { name: 'Create Group' }).click();

    await expect(page.getByText(`${CLAIMED} now manages the Group`)).toBeVisible();
    await expect(page.getByRole('alert')).toContainText(`${NOT_CLAIMED} was not added.`);
    await expect(page.getByText(`is on its way to ${invitedInbox.address}.`)).toBeVisible();
    await page.getByRole('button', { name: 'Done' }).click();
    await expect(page.getByText(`${GROUP_NAME} is created.`)).toBeVisible();
    await expect(cardOf(page)).toContainText(GROUP_CALLSIGN);
    const logo = cardOf(page).locator('img');
    await expect
      .poll(() => logo.evaluate(({ naturalWidth }: HTMLImageElement) => naturalWidth))
      .toBe(100);
  });

  await test.step('the typed Group Type is offered from now on', async () => {
    await page.goto('/groups?create-group');
    await expect(page.locator('datalist option').first()).toHaveAttribute('value', 'Made-up type');
  });

  await test.step('who was added by callsign manages it at once and gets an email', async () => {
    expect((await claimerInbox.nextEmail()).subject).toContain('You now manage a Group');
    await claimer.goto('/groups');
    await expect(cardOf(claimer)).toBeVisible();
  });

  await test.step('the invited address signs up, opens the link of the email and accepts', async () => {
    expect((await invitedInbox.nextEmail()).text_body).toContain('/groups');
    const signUpPage = await newPage();
    await signUpWithout2fa(signUpPage, invitedInbox, invitedPassword);
    const invited = await newPage();
    await invited.goto('/groups');
    await logIn(invited, invitedInbox.address, invitedPassword);
    await expectLoggedInAt(invited, '/groups');
    await expect(invited.getByText("You don't manage a Group yet.")).toBeVisible();
    await invited.getByRole('button', { name: `Accept: ${GROUP_NAME}` }).click();
    await expect(invited.getByText(`You now manage ${GROUP_NAME}.`)).toBeVisible();
    await expect(cardOf(invited)).toBeVisible();
  });

  // The browser itself reports the refused callsign (422). Nothing else may be wrong.
  expect(errors.filter((error) => !error.includes('422'))).toEqual([]);
});

/** The last test of this file, because the requests of the one above count too. */
test('A32_AC3_AC7_changesAndLogosAreLimitedPerAddressAndThePageCanSayWhy', async ({ request }) => {
  const group = '/api/v1/groups/00000000-0000-0000-0000-000000000000';
  // Refused by NCM anyway, because nobody is logged in. nginx counts them all the same.
  const ask = (method: string, path: string, times: number) =>
    Promise.all(Array.from({ length: times }, () => request.fetch(path, { method })));
  const statusesOf = async (method: string, path: string, times: number) =>
    (await ask(method, path, times)).map((answer) => answer.status());

  // A new Group with the most managers that the dialog allows.
  expect(await statusesOf('POST', `${group}/manager-invitations`, 22)).not.toContain(429);
  expect(await statusesOf('POST', '/api/v1/groups', 60)).toContain(429);
  // They all share that limit, also later paths and other ways to write the same one.
  for (const path of [
    group,
    `${group}/later`,
    `${group}/logo/`,
    '/api/v1/group%73',
    '/api/v1//groups',
  ]) {
    expect(await statusesOf('PUT', path, 5), path).toContain(429);
  }

  const uploads = await ask('PUT', `${group}/logo`, 20);
  const refused = uploads.filter((answer) => answer.status() === 429);
  expect(refused.length).toBeGreaterThanOrEqual(8);
  expect(await refused[0]?.json()).toMatchObject({
    code: 'TOO_MANY_REQUESTS',
    detail: 'Too many requests came from your internet address. Try again in a minute.',
  });
  expect(await statusesOf('GET', `${group}/logo`, 40)).not.toContain(429);
});
