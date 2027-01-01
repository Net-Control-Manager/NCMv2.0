import { type APIResponse, expect, type Page } from '@playwright/test';
import { expectToFitAPhone } from '../fitsAPhone';
import { rememberPrivate } from './privateValues';
import { runSql } from './stack';
import { newInbox, newPassword, signUp, waitForLoginLimit } from './steps';
import { test } from './test';

// The log check then looks for them.
const LICENSED = rememberPrivate('W1TST');
const GMRS = rememberPrivate('WRAA001');
const PO_BOX = rememberPrivate('PO Box 74123');
const NON_HAM = rememberPrivate('EMCOMM');

/** With only a PO box, so that NCM looks up no address. */
test.beforeAll(() => {
  const values = `(fcc_id, callsign, service_code, first_name, last_name, po_box, is_damaged) VALUES`;
  const holder = `'Robin', 'Example', '74123', false`;
  runSql(`INSERT INTO ncm.amateur_license ${values} (5, '${LICENSED}', 'HA', ${holder});
    INSERT INTO ncm.gmrs_license ${values} (6, '${GMRS}', 'ZA', ${holder});`);
});

async function signIn(page: Page, field: string, callsign: string, button: string) {
  await page.getByRole('textbox', { name: field }).fill(callsign);
  await page.getByRole('button', { name: button }).click();
}

test('A25_AC13_AC14_AC17_aLicensedStationSignsInStaysSignedInAndSignsOut', async ({ page }) => {
  await page.goto('/');
  await signIn(page, 'Your callsign', 'W1XYZ', 'Submit');
  await expect(page.getByRole('alert')).toContainText('no active license');

  await signIn(page, 'Your callsign', LICENSED.toLowerCase(), 'Submit');
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page.getByText(LICENSED)).toBeVisible();
  await page.reload();
  await expect(page.getByText(LICENSED)).toBeVisible();

  await page.getByRole('button', { name: 'Sign out' }).click();
  await expect(page.getByRole('dialog', { name: 'Welcome to NCM!' })).toBeVisible();
  await expect(page.getByText(LICENSED)).toBeHidden();
});

test('A25_AC18_AC20_aNonHamCallsignIsFreeAgainAfterSigningOut', async ({ page }) => {
  for (let visit = 0; visit < 2; visit += 1) {
    await page.goto('/');
    await signIn(page, 'Non-ham callsign', NON_HAM.toLowerCase(), 'Use this callsign');
    await expect(page.getByText(NON_HAM)).toBeVisible();
    await page.getByRole('button', { name: 'Sign out' }).click();
    await expect(page.getByRole('dialog', { name: 'Welcome to NCM!' })).toBeVisible();
  }
});

async function claim(page: Page, callsign: string, address: string) {
  await signIn(page, 'Your FCC callsign', callsign, 'Continue');
  await page.getByRole('textbox', { name: 'Address on your FCC license' }).fill(address);
  await page.getByRole('button', { name: 'Connect Station' }).click();
}

test('A25_AC1_AC3_AC6_AC7_AC10_aUserClaimsSwitchesAndReleasesStations', async ({
  page,
  browser,
}) => {
  await waitForLoginLimit();
  const context = await browser.newContext(test.info().project.use);
  const guest = await context.newPage();
  await guest.goto('/');
  await signIn(guest, 'Your callsign', LICENSED, 'Submit');
  await expect(guest.getByText(LICENSED)).toBeVisible();
  await signUp(page, newInbox(), newPassword());
  await page.getByRole('button', { name: 'Not now' }).click();
  await page.getByRole('banner').getByRole('link', { name: 'My Account' }).click();

  await test.step('a wrong address is refused, and the right one connects the Station', async () => {
    await claim(page, LICENSED, rememberPrivate('PO Box 86420'));
    await expect(page.getByRole('alert')).toContainText('unable to verify this callsign');
    await page.getByRole('button', { name: 'Close' }).click();
    await claim(page, LICENSED, PO_BOX);
    await expect(page.getByText(`${LICENSED} is connected to your account.`)).toBeVisible();
    await expect(page.getByText('You act as this Station.')).toBeVisible();
  });

  await test.step('the claim ends the callsign sign-in, and the callsign needs a login', async () => {
    await guest.reload();
    await signIn(guest, 'Your callsign', LICENSED, 'Submit');
    await expect(guest.getByRole('alert')).toContainText('Log in to use it.');
  });

  await test.step('the User switches to the GMRS Station', async () => {
    await claim(page, GMRS, PO_BOX);
    await page.getByRole('button', { name: `Act as ${GMRS}` }).click();
    await expect(page.getByRole('button', { name: `Act as ${LICENSED}` })).toBeVisible();
    await expectToFitAPhone(page);
  });

  await test.step('after the release the callsign works without an account again', async () => {
    await page.getByRole('button', { name: `Release ${LICENSED}` }).click();
    await page.getByRole('button', { name: 'Release Station' }).click();
    await expect(page.getByRole('heading', { name: LICENSED })).toBeHidden();
    await guest.getByRole('button', { name: 'Submit' }).click();
    await expect(guest.getByRole('button', { name: 'Sign out' })).toBeVisible();
  });
});

/** The last test of this file, because the requests of the others count too. */
test('A25_AC16_signInsAndClaimsAreLimitedPerAddressButReadingIsNot', async ({ request }) => {
  const statuses = (ask: () => Promise<APIResponse>) =>
    Promise.all(Array.from({ length: 60 }, async () => (await ask()).status()));

  // Refused by NCM anyway, because the CSRF token is missing. nginx counts them all the same.
  for (const path of ['station/sign-in', 'station/temporary-sign-in', 'account/stations']) {
    expect(await statuses(() => request.post(`/api/v1/${path}`)), path).toContain(429);
  }

  expect(await statuses(() => request.get('/api/v1/account/stations'))).not.toContain(429);
});
