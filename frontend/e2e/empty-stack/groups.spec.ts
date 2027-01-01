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

/** Creates a Group with only what it needs, and opens its page. */
async function createGroup(page: Page, name: string) {
  await page.goto('/groups?create-group');
  await page.getByLabel('Group name').fill(name);
  await page.getByLabel('Callsign', { exact: true }).fill(GROUP_CALLSIGN);
  await page.getByLabel('Group Type').fill('Club');
  await page.getByRole('button', { name: 'Create Group' }).click();
  await page.getByRole('link', { name: /^Manage Group/ }).click();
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

/** Needs the claimed callsign of the test above. */
test('A33_AC2_AC3_AC4_AC5_AC6_AC7_AC8_aGroupIsChangedByTwoManagersAndDeleted', async ({
  page,
  browser,
}) => {
  // Two people sign up and two log in, and each waits for the login limit.
  test.setTimeout(180_000);
  const errors = collectBrowserErrors(page);
  const newPage = async () => (await browser.newContext(test.info().project.use)).newPage();
  const ownerInbox = newInbox();
  const otherInbox = newInbox();
  const password = newPassword();
  const otherPassword = newPassword();
  const name = rememberPrivate('Madeup Hills SKYWARN');
  const otherName = rememberPrivate('Madeup Hills Weather Watch');
  const website = rememberPrivate('https://madeup-hills.example.org');
  const managers = page.getByRole('list', { name: 'Group Managers' });
  await signUpWithout2fa(page, ownerInbox, password);
  const other = await newPage();
  await signUpWithout2fa(other, otherInbox, otherPassword);

  /** On the home page of someone who is logged in, in the same tab. */
  async function changeUser(tab: Page, inbox: Inbox, newUsersPassword: string) {
    await waitForLoginLimit();
    await tab.getByRole('button', { name: 'Log out' }).click();
    await tab.getByRole('link', { name: 'Log in' }).click();
    await logIn(tab, inbox.address, newUsersPassword);
    await expectLoggedInAtHome(tab);
  }

  async function inviteAndAccept() {
    await page.getByLabel('Callsign or email address').fill(otherInbox.address);
    await page.getByRole('button', { name: 'Add manager' }).click();
    await expect(page.getByText(`is on its way to ${otherInbox.address}.`)).toBeVisible();
    expect((await otherInbox.nextEmail()).text_body).toContain('/groups');
    await other.goto('/groups');
    await other.getByRole('button', { name: /^Accept/ }).click();
    await expect(other.getByText(/^You now manage/)).toBeVisible();
  }

  await test.step('a new Group opens from My Groups', async () => {
    await page.goto('/groups?create-group');
    await page.getByLabel('Group name').fill(name);
    await page.getByLabel('Callsign', { exact: true }).fill(GROUP_CALLSIGN);
    await page.getByLabel('Group Type').fill('SKYWARN');
    await page.getByRole('button', { name: 'Create Group' }).click();
    await page.getByRole('link', { name: `Manage Group: ${name}` }).click();
    await expect(page.getByRole('heading', { level: 1, name })).toBeVisible();
  });

  await test.step('a logo is uploaded, shown and removed', async () => {
    const logo = page.getByRole('region', { name: 'Logo' });
    await logo.getByLabel('New logo').setInputFiles(LOGO);
    await logo.getByRole('button', { name: 'Save logo' }).click();
    await expect(logo.getByText('The new logo is saved.')).toBeVisible();
    await expect
      .poll(() => logo.locator('img').evaluate((img: HTMLImageElement) => img.naturalWidth))
      .toBe(100);
    await logo.getByRole('button', { name: 'Remove logo' }).click();
    await page.getByRole('dialog').getByRole('button', { name: 'Remove logo' }).click();
    await expect(logo.getByText('The logo is removed.')).toBeVisible();
  });

  await test.step('frequencies are added, changed, reordered and removed in the row', async () => {
    const frequencies = page.getByRole('region', { name: 'Group frequencies' });
    const rows = frequencies.getByRole('listitem');
    for (const frequency of ['146.520 MHz', '146.550 MHz']) {
      await frequencies.getByRole('button', { name: 'Add Frequency' }).click();
      await frequencies.getByLabel('Band').selectOption({ index: 1 });
      await frequencies.getByLabel('Frequency', { exact: true }).fill(frequency);
      await frequencies.getByRole('button', { name: 'Save frequency' }).click();
      await expect(rows.last()).toContainText(frequency);
      await expect(frequencies.getByRole('button', { name: 'Add Frequency' })).toBeFocused();
    }
    await rows.first().getByRole('button', { name: /^Edit/ }).click();
    await frequencies.getByLabel('Backup (optional)').fill('Simplex');
    await frequencies.getByRole('button', { name: 'Save frequency' }).click();
    await expect(rows.first()).toContainText('Backup: Simplex');
    await frequencies.getByRole('button', { name: 'Change the order' }).click();
    await frequencies.getByRole('button', { name: /^Move down: 146.520/ }).click();
    await frequencies.getByRole('button', { name: 'Save order' }).click();
    await expect(frequencies.getByText('The new order is saved.')).toBeVisible();
    await page.reload();
    await expect(rows.last()).toContainText('Backup: Simplex');
    await rows
      .first()
      .getByRole('button', { name: /^Remove/ })
      .click();
    await rows
      .first()
      .getByRole('button', { name: /^Yes, remove/ })
      .click();
    await expect(frequencies.getByText(/^146.550 MHz .* is removed.$/)).toBeVisible();
    await expect(rows).toHaveCount(1);
  });

  await test.step('managers are added and removed, and an invitation is withdrawn', async () => {
    const unwanted = rememberPrivate('unwanted@example.com');
    await page.getByRole('link', { name: 'Group Managers' }).click();
    await expect(page.getByText('To leave, add another manager first.')).toBeVisible();
    await page.getByLabel('Callsign or email address').fill(CLAIMED);
    await page.getByRole('button', { name: 'Add manager' }).click();
    await expect(managers.getByText('Robin Example')).toBeVisible();
    await page.getByLabel('Callsign or email address').fill(unwanted);
    await page.getByRole('button', { name: 'Add manager' }).click();
    await page.getByRole('button', { name: `Withdraw the invitation to ${unwanted}` }).click();
    await page.getByRole('button', { name: 'Withdraw invitation' }).click();
    await expect(page.getByText('There are no open invitations.')).toBeVisible();
    await page.getByRole('button', { name: `Remove ${CLAIMED}` }).click();
    await page.getByRole('button', { name: 'Remove manager' }).click();
    await expect(page.getByText(`${CLAIMED} no longer manages the Group.`)).toBeVisible();
  });

  await test.step('someone who leaves does not find the Group any more', async () => {
    await inviteAndAccept();
    await other.getByRole('link', { name: `Manage Group: ${name}` }).click();
    await expect(other).toHaveURL(/\/groups\/[\w-]+$/);
    const groupPage = new URL(other.url()).pathname;
    await other.getByRole('link', { name: 'Group Managers' }).click();
    await other.getByRole('button', { name: 'Leave this Group' }).click();
    await other.getByRole('button', { name: 'Leave Group' }).click();
    await expect(other.getByText(`You no longer manage ${name}.`)).toBeVisible();
    await expect(other).toHaveURL('/groups');
    for (const section of ['', '/managers', '/templates', '/nowhere']) {
      await other.goto(groupPage + section);
      await expect(other.getByRole('heading', { name: "This page doesn't exist" })).toBeVisible();
    }
  });

  await test.step('the next User in the same tab does not read which Group it was', async () => {
    await other.goto('/groups');
    await inviteAndAccept();
    await other.getByRole('link', { name: `Manage Group: ${name}` }).click();
    await other.getByRole('link', { name: 'Group Managers' }).click();
    await other.getByRole('button', { name: 'Leave this Group' }).click();
    await other.getByRole('button', { name: 'Leave Group' }).click();
    await expect(other.getByText(`You no longer manage ${name}.`)).toBeVisible();
    await other.getByRole('link', { name: 'NCM' }).first().click();
    await changeUser(other, ownerInbox, password);

    await other.goBack();
    await other.goBack();
    await expect(other).toHaveURL('/groups');
    await expect(other.getByRole('link', { name: `Manage Group: ${name}` })).toBeVisible();
    await expect(other.getByText(/You no longer manage/)).toBeHidden();

    await other.goto('/');
    await changeUser(other, otherInbox, otherPassword);
  });

  await test.step('two managers who save at the same time do not overwrite each other', async () => {
    await inviteAndAccept();
    await other.getByRole('link', { name: `Manage Group: ${name}` }).click();
    await page.getByRole('link', { name: 'Group Information' }).click();
    await page.getByLabel('Group name').fill('Lost name');
    await page.getByLabel('Website').fill(website);
    await other.getByLabel('Group name').fill(otherName);
    await other.getByRole('button', { name: 'Save information' }).click();
    await expect(other.getByText('The information is saved.')).toBeVisible();

    await page.getByRole('button', { name: 'Save information' }).click();
    await expect(page.getByText(/Another manager changed the Group first/)).toBeVisible();
    await expect(page.getByText(`Group name: ${otherName}`)).toBeVisible();
    await expect(page.getByLabel('Website')).toHaveValue(website);
    await page.getByLabel('Group name').fill(otherName);
    await page.getByRole('button', { name: 'Save information' }).click();
    await expect(page.getByText('The information is saved.')).toBeVisible();
    await other.reload();
    await expect(other.getByLabel('Website')).toHaveValue(website);
  });

  await test.step('the Group is deleted after a login, and the other manager gets an email', async () => {
    // Waiting 10 minutes takes too long, so the first answer is the one the API would give then.
    // The password and the second request are real.
    await page.route(
      /\/api\/v1\/groups\/[\w-]+$/,
      (route) =>
        route.request().method() === 'DELETE'
          ? route.fulfill({
              status: 403,
              contentType: 'application/problem+json',
              body: JSON.stringify({ code: 'RECENT_PASSWORD_REQUIRED', detail: 'Log in again.' }),
            })
          : route.fallback(),
      { times: 1 },
    );
    await page.getByRole('button', { name: 'Delete this Group' }).click();
    await page.getByRole('button', { name: 'Delete Group' }).click();
    const proof = page.getByRole('dialog', { name: "Confirm it's you" });
    await proof.getByLabel('Password').fill(password);
    await proof.getByRole('button', { name: 'Continue' }).click();

    await expect(page.getByText(`${otherName} is deleted.`)).toBeVisible();
    await expect(page).toHaveURL('/groups');
    await expect(page.getByText("You don't manage a Group yet.")).toBeVisible();
    expect((await otherInbox.nextEmail()).subject).toContain('deleted');
    await other.reload();
    await expect(other.getByRole('heading', { name: "This page doesn't exist" })).toBeVisible();
  });

  // The browser itself reports the conflict (409) and the old login (403). Nothing else may be wrong.
  expect(errors.filter((error) => !/409|403/.test(error))).toEqual([]);
});

test('A34_AC1_AC2_AC4_AC5_AC6_AC7_AC8_AC9_aNetTemplateWithARollCall', async ({ page }) => {
  // Signing up waits for the login limit.
  test.setTimeout(120_000);
  const errors = collectBrowserErrors(page);
  const netTemplate = rememberPrivate('Madeup Monday Net');
  const rollCall = rememberPrivate('Madeup Officers');
  const ownBand = rememberPrivate('Madeup hill repeater');
  const callsigns = ['W8AAA', 'W8BBB', 'W8CCC'].map(rememberPrivate) as [string, string, string];
  const [first, second, third] = callsigns;
  const dialog = page.getByRole('dialog');
  const order = dialog.getByRole('button', { name: /^Move / });
  const handle = (callsign: string) =>
    dialog.getByRole('button', { name: new RegExp(`^Move ${callsign},`) });

  async function expectOrder(...expected: string[]) {
    await expect(order).toHaveCount(expected.length);
    for (const [index, callsign] of expected.entries()) {
      await expect(order.nth(index)).toHaveAccessibleName(
        `Move ${callsign}, place ${(index + 1).toString()}`,
      );
    }
  }

  await signUpWithout2fa(page, newInbox());
  await createGroup(page, rememberPrivate('Madeup Net Club'));
  await page.getByRole('link', { name: 'Net Templates' }).click();

  await test.step('a Roll Call gets its order by mouse and by keyboard', async () => {
    await page.getByRole('button', { name: 'Create New Roll Call' }).click();
    await dialog.getByLabel('Roll Call name').fill(rollCall);
    for (const callsign of callsigns) {
      await dialog.getByLabel('Add a callsign').fill(callsign.toLowerCase());
      await page.keyboard.press('Enter');
    }
    await expectOrder(first, second, third);

    await handle(third).hover();
    await page.mouse.down();
    await handle(first).hover();
    await handle(first).hover();
    await page.mouse.up();
    await expectOrder(third, first, second);

    await handle(third).press('Space');
    await expect(page.getByText(`${third} is picked up`)).toBeAttached();
    // dnd-kit listens for the arrow keys a moment after the callsign is picked up.
    await expect(async () => {
      await page.keyboard.press('ArrowDown');
      await expect(page.getByText(`${third} is now over place 2 of 3.`)).toBeAttached({
        timeout: 1_000,
      });
    }).toPass();
    await page.keyboard.press('Space');
    await expectOrder(first, third, second);

    await dialog.getByRole('button', { name: 'Create Roll Call' }).click();
    await expect(page.getByText(`The Roll Call “${rollCall}” is saved.`)).toBeVisible();
    await page.reload();
    await page.getByRole('button', { name: rollCall, exact: true }).click();
    await expectOrder(first, third, second);
    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
  });

  await test.step('a Net Template is created with a new Band and a new Roll Call', async () => {
    await page.getByRole('link', { name: 'Create New Net Template' }).click();
    await page.getByLabel('Net Template name').fill(netTemplate);
    await page.getByLabel('Net Type').fill('weekly');
    await page.getByRole('button', { name: 'Group name {group}' }).click();
    for (const band of ['2M', ownBand]) {
      await page.getByLabel('Net Bands (optional)').fill(band);
      await page.keyboard.press('Enter');
    }
    await page.getByLabel('Primary frequency').fill('146.520 MHz');
    await page.getByRole('button', { name: 'Create New Roll Call' }).click();
    await dialog.getByLabel('Roll Call name').fill(`${rollCall} 2`);
    await dialog.getByRole('button', { name: 'Create Roll Call' }).click();
    await expect(dialog).toBeHidden();
    await expect(page.getByLabel('Roll Call (optional)').locator(':checked')).toHaveText(
      `${rollCall} 2`,
    );
    await page.getByRole('button', { name: 'Create Net Template' }).click();

    await expect(page.getByText(`The Net Template “${netTemplate}” is saved.`)).toBeVisible();
    const cells = page.getByRole('table', { name: 'Net Templates' }).getByRole('cell');
    await expect(cells.nth(1)).toContainText('Weekly');
    await expect(cells.nth(2)).toContainText(`2m, ${ownBand}`);
    await expect(cells.nth(3)).toContainText('146.520 MHz (2m)');
    await expect(cells.nth(4)).toContainText(`${rollCall} 2`);
  });

  await test.step('a Roll Call that is deleted meanwhile does not come back', async () => {
    await page.getByRole('link', { name: netTemplate, exact: true }).click();
    await page.getByLabel('Net Bands (optional)').fill('40m');
    await page.keyboard.press('Enter');
    await page.getByLabel('Frequency', { exact: true }).fill('7.2 MHz');
    const other = await page.context().newPage();
    await other.goto(page.url().replace(/\/[\w-]+$/, ''));
    await other.getByRole('button', { name: `Delete ${rollCall} 2` }).click();
    await expect(other.getByRole('dialog')).toContainText(`These use it now: “${netTemplate}”.`);
    await other.getByRole('button', { name: 'Delete Roll Call' }).click();
    await expect(other.getByText(`“${rollCall} 2” is deleted.`)).toBeVisible();
    await other.close();

    await page.getByRole('button', { name: 'Save Net Template' }).click();
    await expect(page.getByText(/Another manager changed this Net Template first/)).toBeVisible();
    await expect(page.getByText('already shown here: Roll Call.')).toBeVisible();
    await expect(page.getByRole('button', { name: 'Remove 40m' })).toBeVisible();
    await page.getByRole('button', { name: 'Save Net Template' }).click();

    await expect(page.getByText(`The Net Template “${netTemplate}” is saved.`)).toBeVisible();
    await page.reload();
    const cells = page.getByRole('table', { name: 'Net Templates' }).getByRole('cell');
    await expect(cells.nth(2)).toContainText(`2m, ${ownBand}, 40m`);
    await expect(cells.nth(4)).toContainText('None');
  });

  await test.step('a deleted Net Template is not found any more', async () => {
    await page.getByRole('link', { name: netTemplate, exact: true }).click();
    await expect(page.getByLabel('Net Template name')).toHaveValue(netTemplate);
    await expect(page.getByLabel('Primary frequency')).toHaveValue('146.520 MHz');
    const address = page.url();
    await page.getByRole('link', { name: 'Back to Net Templates' }).click();
    await page.getByRole('button', { name: `Delete ${netTemplate}` }).click();
    await page.getByRole('button', { name: 'Delete Net Template' }).click();
    await expect(page.getByText(`“${netTemplate}” is deleted.`)).toBeVisible();

    await page.goto(address);
    await expect(page.getByRole('heading', { name: "This page doesn't exist" })).toBeVisible();
  });

  // The browser itself reports the conflict (409). Nothing else may be wrong.
  expect(errors.filter((error) => !error.includes('409'))).toEqual([]);
});

test('A35_AC1_AC2_AC3_AC4_AC5_AC6_preamblesAndClosings', async ({ page }) => {
  // Signing up waits for the login limit.
  test.setTimeout(120_000);
  const errors = collectBrowserErrors(page);
  const preamble = rememberPrivate('Madeup Opening Words');
  const closing = rememberPrivate('Madeup Last Words');
  const words = rememberPrivate('Madeup evening everyone');
  const dialog = page.getByRole('dialog');
  const text = dialog.getByRole('textbox', { name: 'Text' });

  await signUpWithout2fa(page, newInbox());
  await createGroup(page, rememberPrivate('Madeup Text Club'));
  await page.getByRole('link', { name: 'Preambles & Closings' }).click();

  await test.step('a Preamble is written with its formatting', async () => {
    await page.getByRole('button', { name: 'Create New Preamble' }).click();
    await dialog.getByLabel('Name').fill(preamble);
    await dialog.getByRole('button', { name: 'Heading', exact: true }).click();
    await expect(text).toBeFocused();
    await page.keyboard.type(words);
    await page.keyboard.press('Enter');
    await page.keyboard.press('Control+i');
    await page.keyboard.type('Listen first.');
    await dialog.getByRole('button', { name: 'Create Preamble' }).click();

    await expect(page.getByText(`The Preamble “${preamble}” is saved.`)).toBeVisible();
    await page.reload();
    await page.getByRole('button', { name: preamble, exact: true }).click();
    await expect(text.getByRole('heading', { level: 3 })).toHaveText(words);
    await expect(text.locator('em')).toHaveText('Listen first.');
    await page.keyboard.press('Escape');
    await expect(dialog).toBeHidden();
  });

  const group = new URL(page.url()).pathname.replace('/preambles', '').replace('/groups/', '');
  const api = `/api/v1/groups/${group}`;
  const headers = async () => {
    const cookies = await page.context().cookies();
    return { 'X-XSRF-TOKEN': cookies.find(({ name }) => name.includes('XSRF'))?.value ?? '' };
  };

  await test.step('a script that is sent directly to NCM is not stored', async () => {
    const answer = await page.request.post(`${api}/closings`, {
      headers: await headers(),
      data: {
        name: closing,
        text:
          '<p onclick="alert(1)" style="color:red">Good night<script>alert(1)</script></p>' +
          '<img src="x" onerror="alert(1)"><a href="javascript:alert(1)">73</a>',
      },
    });
    expect(answer.status()).toBe(201);
    expect(runSql(`SELECT text FROM ncm.group_closing WHERE name = '${closing}';`)).toContain(
      '<p>Good night</p>73',
    );

    await page.reload();
    await page.getByRole('button', { name: closing, exact: true }).click();
    await expect(text).toContainText('Good night');
    await expect(text.locator('script, img, a, [onclick], [style]')).toHaveCount(0);
  });

  await test.step('someone else changes the Closing meanwhile', async () => {
    const [stored] = (await (await page.request.get(`${api}/closings`)).json()) as {
      id: string;
      version: number;
    }[];
    const answer = await page.request.put(
      `${api}/closings/${stored?.id ?? ''}?version=${(stored?.version ?? 0).toString()}`,
      { headers: await headers(), data: { name: closing, text: '<h4>Of others</h4>' } },
    );
    expect(answer.status()).toBe(200);

    await text.click();
    await page.keyboard.press('Control+End');
    await page.keyboard.type(' and thanks');
    await dialog.getByRole('button', { name: 'Save Closing' }).click();
    await expect(dialog.getByText(/Another manager changed this Closing first/)).toBeVisible();
    await expect(dialog.getByRole('group', { name: /^Saved text of/ })).toHaveText('Of others');
    await expect(text).toContainText('and thanks');
    await dialog.getByRole('button', { name: 'Save Closing' }).click();
    await expect(page.getByText(`The Closing “${closing}” is saved.`)).toBeVisible();
  });

  await test.step('a deleted Closing is gone, but stays in the database', async () => {
    await page.getByRole('button', { name: `Delete ${closing}` }).click();
    await dialog.getByRole('button', { name: 'Delete Closing' }).click();
    await expect(page.getByText(`The Closing “${closing}” is deleted.`)).toBeVisible();
    await expect(page.getByText('There are no Closings yet.')).toBeVisible();
    expect(
      runSql(`SELECT text FROM ncm.group_closing WHERE is_deleted AND name = '${closing}';`),
    ).toContain('and thanks');
  });

  // The browser itself reports the conflict (409). Nothing else may be wrong.
  expect(errors.filter((error) => !error.includes('409'))).toEqual([]);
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
