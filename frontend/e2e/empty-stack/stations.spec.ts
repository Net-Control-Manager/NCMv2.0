import { expect, type Page, test } from '@playwright/test';
import { rememberPrivate } from './privateValues';
import { runSql } from './stack';

// The log check then looks for them.
const LICENSED = rememberPrivate('W1TST');
const NON_HAM = rememberPrivate('EMCOMM');

/** With only a PO box, so that NCM looks up no address. */
test.beforeAll(() => {
  runSql(`INSERT INTO ncm.amateur_license
      (fcc_id, callsign, service_code, first_name, last_name, po_box, is_damaged)
    VALUES (5, '${LICENSED}', 'HA', 'Robin', 'Example', '123', false);`);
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
