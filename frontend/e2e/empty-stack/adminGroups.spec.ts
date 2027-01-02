import { expect, type Page } from '@playwright/test';
import { collectBrowserErrors } from '../browserErrors';
import { expectToFitAPhone } from '../fitsAPhone';
import { rememberPrivate } from './privateValues';
import {
  addLicense,
  claimStation,
  createGroup,
  newInbox,
  setUpAnAdmin,
  signUpWithout2fa,
} from './steps';
import { test } from './test';
import { totpCode } from './totpCode';

// The log check then looks for them.
const OLD_NAME = rememberPrivate('Madeup Creek Net Club');
const NEW_NAME = rememberPrivate('Madeup Creek Emergency Nets');
const GROUP_CALLSIGN = rememberPrivate('W9YYY');
const CLAIMED = rememberPrivate('W7YYY');
const FIRST_TYPE_NAME = 'Madeup sort of Group';
const NEW_TYPE = 'Madeup kind of Group';
const PO_BOX = '75321';

test.beforeAll(() => {
  addLicense({ id: 8, callsign: CLAIMED, poBox: PO_BOX });
});

const rowOf = (page: Page, name: string) => page.getByRole('row').filter({ hasText: name });

async function searchGroups(page: Page, text: string) {
  await page
    .getByRole('navigation', { name: 'Admin pages' })
    .getByRole('link', { name: 'Groups', exact: true })
    .click();
  await page.getByRole('searchbox', { name: 'Name, callsign or manager' }).fill(text);
  await page.getByRole('button', { name: 'Search' }).click();
}

test('A37_AC1_AC2_AC3_AC4_AC5_AC6_AC7_anAdminFindsChangesAndRestoresAGroup', async ({
  page: admin,
  browser,
}) => {
  // Two Users and an Admin get accounts, and each waits for the login limit.
  test.setTimeout(150_000);
  const errors = collectBrowserErrors(admin);
  const newPage = async () => (await browser.newContext(test.info().project.use)).newPage();
  const ownerInbox = newInbox();
  const addedInbox = newInbox();
  const owner = await newPage();
  await signUpWithout2fa(owner, ownerInbox);
  await createGroup(owner, OLD_NAME, GROUP_CALLSIGN);
  await expect(owner.getByRole('heading', { level: 1, name: OLD_NAME })).toBeVisible();
  const groupPath = new URL(owner.url()).pathname;
  const added = await newPage();
  await signUpWithout2fa(added, addedInbox);
  await claimStation(added, CLAIMED, PO_BOX);
  const secret = await setUpAnAdmin(admin);

  await test.step('AC1, AC7: the Admin finds the Group by the address of its manager', async () => {
    await searchGroups(admin, ownerInbox.address);
    await expect(rowOf(admin, OLD_NAME)).toContainText('Active');
    await expect(admin.getByText('1 entry')).toBeVisible();
    await expect(admin).toHaveURL('/admin/groups');
    await admin.getByRole('link', { name: OLD_NAME }).click();
    await expect(admin).toHaveURL(`/admin${groupPath}`);
  });

  await test.step('AC2, AC6: a change asks for a code and keeps what was typed', async () => {
    // Waiting 10 minutes takes too long, so the first answer is the one the API would give then.
    // The code and the second request are real.
    await admin.route(
      '**/api/v1/admin/groups/*/names',
      (route) =>
        route.fulfill({
          status: 403,
          contentType: 'application/problem+json',
          body: JSON.stringify({ code: 'RECENT_CODE_REQUIRED', detail: 'Enter a code.' }),
        }),
      { times: 1 },
    );
    await admin.getByLabel('Group name').fill(NEW_NAME);
    await admin.getByLabel('Group Type').selectOption('ARES/RACES');
    await admin.getByRole('button', { name: 'Save information' }).click();
    const proof = admin.getByRole('dialog', { name: "Confirm it's you" });
    await proof.getByLabel('Code from your app').fill(totpCode(secret, 1));
    await proof.getByRole('button', { name: 'Continue' }).click();

    await expect(admin.getByText('The information is saved.')).toBeVisible();
    await expect(admin.getByRole('heading', { level: 1, name: NEW_NAME })).toBeVisible();
    await owner.reload();
    await expect(owner.getByLabel('Group name')).toHaveValue(NEW_NAME);
    await expect(owner.getByLabel('Group Type')).toHaveValue('ARES/RACES');
  });

  await test.step('AC2: the Admin adds a manager by callsign, who gets an email', async () => {
    await admin.getByRole('link', { name: 'Group Managers' }).click();
    await admin.getByLabel('Callsign or email address').fill(CLAIMED);
    await admin.getByRole('button', { name: 'Add manager' }).click();
    await expect(admin.getByText(`${CLAIMED} now manages the Group`)).toBeVisible();
    await expect(admin.getByRole('listitem').filter({ hasText: addedInbox.address })).toContainText(
      CLAIMED,
    );
    expect((await addedInbox.nextEmail()).text_body).toContain('NCM Admin added you');
    await added.goto(groupPath);
    await expect(added.getByRole('heading', { level: 1, name: NEW_NAME })).toBeVisible();

    await admin.getByLabel('Callsign or email address').fill(newInbox().address);
    await admin.getByRole('button', { name: 'Add manager' }).click();
    await expect(admin.getByText(/An invitation is on its way/)).toBeVisible();
    await expect(admin.getByRole('button', { name: /^Withdraw the invitation/ })).toBeVisible();
  });

  await test.step('AC4: the Group comes back after its manager deleted it', async () => {
    await owner.getByRole('button', { name: 'Delete this Group' }).click();
    await owner.getByRole('button', { name: 'Delete Group' }).click();
    await expect(owner.getByText(`${NEW_NAME} is deleted.`)).toBeVisible();
    await searchGroups(admin, GROUP_CALLSIGN);
    await admin.getByRole('combobox', { name: 'Status' }).selectOption('Deleted');
    await expect(rowOf(admin, NEW_NAME)).toContainText('Deleted');
    await admin.getByRole('link', { name: NEW_NAME }).click();
    await expect(admin.getByText('This Group is deleted.')).toBeVisible();
    await expect(admin.getByRole('button', { name: 'Save information' })).toBeHidden();
    await expectToFitAPhone(admin);

    await admin.getByRole('button', { name: 'Restore this Group' }).click();
    await admin.getByRole('button', { name: 'Restore Group' }).click();

    const message = admin.getByText(`${NEW_NAME} is restored.`);
    await expect(message).toContainText(CLAIMED);
    await expect(message).toContainText(ownerInbox.address);
    await expect(admin.locator(':focus')).toContainText(`${NEW_NAME} is restored.`);
    await admin.getByRole('link', { name: 'Group Managers' }).click();
    await expect(admin.getByText('There are no open invitations.')).toBeVisible();
    await added.reload();
    await expect(added.getByRole('heading', { level: 1, name: NEW_NAME })).toBeVisible();
  });

  await test.step('AC3: what only a manager changes, the Admin changes as one and then sees it', async () => {
    await admin.getByRole('link', { name: 'Group Information' }).click();
    const readOnly = admin.getByRole('region', { name: 'Website, description and logo' });
    await expect(readOnly.getByRole('textbox')).toBeHidden();
    await readOnly.getByRole('link', { name: 'Users' }).click();
    const users = admin.getByRole('searchbox', { name: 'Email address or callsign' });
    await users.fill(ownerInbox.address);
    await admin.getByRole('button', { name: 'Search' }).click();
    await admin.getByRole('button', { name: `Manage ${ownerInbox.address}` }).click();
    await admin.getByRole('button', { name: 'Act as this User' }).click();
    await admin
      .getByRole('dialog', { name: 'Act as this User?' })
      .getByRole('button', { name: 'Act as this User' })
      .click();
    const banner = admin.getByRole('region', { name: 'Acting as a User' });
    await expect(banner).toBeVisible();
    await admin.getByRole('link', { name: 'My Groups' }).click();
    await admin.getByRole('link', { name: /^Manage Group/ }).click();
    await admin.getByLabel('Website').fill('https://example.org/changed');
    await admin.getByRole('button', { name: 'Save information' }).click();
    await expect(admin.getByText('The information is saved.')).toBeVisible();

    await banner.getByRole('button', { name: 'Stop' }).click();
    await expect(admin).toHaveURL('/admin/users');
    await searchGroups(admin, GROUP_CALLSIGN);
    await admin.getByRole('link', { name: NEW_NAME }).click();
    await expect(readOnly).toContainText('https://example.org/changed');
  });

  await test.step('AC5: a new default Group Type can be chosen, and stays where it is used', async () => {
    await admin.getByRole('link', { name: 'Groups', exact: true }).click();
    await admin.getByRole('link', { name: 'Group Types, Net Types and Bands' }).click();
    await admin.getByRole('button', { name: 'Create New Group Type' }).click();
    await admin.getByLabel('Name', { exact: true }).fill(FIRST_TYPE_NAME);
    await admin.getByRole('button', { name: 'Create Group Type' }).click();
    await expect(admin.getByText(`“${FIRST_TYPE_NAME}” is saved.`)).toBeVisible();

    const offered = added.locator(`datalist option[value="${NEW_TYPE}"]`);
    await added.goto(groupPath);
    await expect(added.locator(`datalist option[value="${FIRST_TYPE_NAME}"]`)).toHaveCount(1);
    await added.getByLabel('Group Type').fill(FIRST_TYPE_NAME);
    await added.getByRole('button', { name: 'Save information' }).click();
    await expect(added.getByText('The information is saved.')).toBeVisible();

    // The manager's page is still open and has the old name.
    await admin.getByRole('button', { name: `Edit ${FIRST_TYPE_NAME}` }).click();
    await admin.getByLabel('Name', { exact: true }).fill(NEW_TYPE);
    await admin.getByRole('button', { name: 'Save Group Type' }).click();
    await expect(admin.getByText(`“${NEW_TYPE}” is saved.`)).toBeVisible();
    await added.getByLabel('Website (optional)').fill('https://example.org/renamed');
    await added.getByRole('button', { name: 'Save information' }).click();
    await expect(added.getByLabel('Group Type')).toHaveValue(NEW_TYPE);

    await admin.getByRole('button', { name: `Remove ${NEW_TYPE}` }).click();
    await admin.getByRole('button', { name: 'Remove Group Type' }).click();
    await expect(admin.getByText(`“${NEW_TYPE}” is removed.`)).toBeVisible();
    await added.reload();
    await expect(added.getByLabel('Group Type')).toHaveValue(NEW_TYPE);
    await expect(added.locator('datalist option[value="Club"]')).toHaveCount(1);
    await expect(offered).toHaveCount(0);
  });

  await test.step('AC6: the record says what was done, without names', async () => {
    await admin.getByRole('link', { name: 'Admin Actions' }).click();
    const record = admin.getByRole('table', { name: 'Admin actions' });
    await expect(record).toContainText('Default entry removed');
    await expect(record).toContainText('Group restored');
    await expect(record).toContainText('Manager of a Group added');
    await expect(record).toContainText("Group's information changed");
    await expect(record).not.toContainText(NEW_NAME);
    await expect(record).not.toContainText(CLAIMED);
  });

  // The browser itself reports the answer that wants a code (403). Nothing else may be wrong.
  expect(errors.filter((error) => !error.includes('403'))).toEqual([]);
});
