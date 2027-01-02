import { createHash, randomBytes, randomInt, randomUUID } from 'node:crypto';
import { setTimeout as wait } from 'node:timers/promises';
import { expect, type Page } from '@playwright/test';
import { Inbox } from './inbox';
import { rememberCookies, rememberPrivate } from './privateValues';
import { runSql } from './stack';
import { readSecret, totpCode } from './totpCode';

/** nginx allows 20 login and email requests at once, and then one every 2 seconds. */
const TIME_FOR_FOUR_REQUESTS = 8_000;

/** Call it before each test, so the tests together don't reach that limit. */
export function waitForLoginLimit() {
  return wait(TIME_FOR_FOUR_REQUESTS);
}

export function newInbox() {
  return new Inbox(`${randomUUID()}@example.com`);
}

export function newPassword() {
  return rememberPrivate(randomBytes(18).toString('base64'));
}

/** Written as NCM saves it, so the log check looks for the right text. */
export function newPhoneNumber() {
  return rememberPrivate(`+1 402-555-${randomInt(1_000, 10_000).toString()}`);
}

export async function askForLink(page: Page, path: string, email: string) {
  await page.goto(path);
  await page.getByLabel('Email address').fill(email);
  await page.getByRole('button', { name: 'Send link' }).click();
  await expect(page.getByRole('heading', { name: 'Check your email' })).toBeVisible();
}

/** Fills in the two fields for a new password. */
export async function choosePassword(page: Page, password: string, buttonName: string) {
  await page.getByLabel('New password', { exact: true }).fill(password);
  await page.getByLabel('Repeat the new password').fill(password);
  await page.getByRole('button', { name: buttonName }).click();
}

/** Ends with the 2FA popup on the screen. */
export async function signUp(page: Page, inbox: Inbox, password: string) {
  await askForLink(page, '/signup', inbox.address);
  const link = await inbox.nextLink();
  await page.goto(link);
  await page.getByLabel('Phone number (optional)').fill(newPhoneNumber());
  await choosePassword(page, password, 'Create account');
  await expect(page.getByRole('dialog', { name: 'Protect your account' })).toBeVisible();
  return link;
}

export async function logIn(page: Page, email: string, password: string) {
  await page.getByLabel('Email address').fill(email);
  await page.getByLabel('Password').fill(password);
  await page.getByRole('button', { name: 'Log in' }).click();
}

export async function enterCode(page: Page, label: string, code: string, buttonName: string) {
  await page.getByLabel(label).fill(code);
  await page.getByRole('button', { name: buttonName }).click();
}

export function expectLoggedInAtHome(page: Page) {
  return expectLoggedInAt(page, '/');
}

/** Someone who opened a page that needs a login gets there after it (spec A3.2 AC11). */
export async function expectLoggedInAt(page: Page, path: string) {
  await expect(page).toHaveURL(path);
  await expect(page.getByRole('button', { name: 'Log out' })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Log in' })).toBeHidden();
  await rememberCookies(page);
}

/** Ends at the home page. */
export async function signUpWithout2fa(page: Page, inbox: Inbox, password = newPassword()) {
  await waitForLoginLimit();
  await signUp(page, inbox, password);
  await page.getByRole('button', { name: 'Not now' }).click();
  await expectLoggedInAtHome(page);
}

/** A license of the FCC with only a PO box, so that NCM looks up no address. */
export function addLicense(license: { id: number; callsign: string; poBox: string }) {
  rememberPrivate(`PO Box ${license.poBox}`);
  runSql(`INSERT INTO ncm.amateur_license
    (fcc_id, callsign, service_code, first_name, last_name, po_box, is_damaged)
    VALUES (${license.id.toString()}, '${license.callsign}', 'HA', 'Robin', 'Example', '${license.poBox}', false);`);
}

/** Connects a Station of `addLicense` to the account. */
export async function claimStation(page: Page, callsign: string, poBox: string) {
  await page.goto('/account');
  await page.getByRole('textbox', { name: 'Your FCC callsign' }).fill(callsign);
  await page.getByRole('button', { name: 'Continue' }).click();
  await page.getByRole('textbox', { name: 'Address on your FCC license' }).fill(`PO Box ${poBox}`);
  await page.getByRole('button', { name: 'Connect Station' }).click();
  await expect(page.getByText(`${callsign} is connected to your account.`)).toBeVisible();
}

/** Creates a Group with only what it needs, and opens its page. */
export async function createGroup(page: Page, name: string, callsign: string) {
  await page.goto('/groups?create-group');
  await page.getByLabel('Group name').fill(name);
  await page.getByLabel('Callsign', { exact: true }).fill(callsign);
  await page.getByLabel('Group Type').fill('Club');
  await page.getByRole('button', { name: 'Create Group' }).click();
  await page.getByRole('link', { name: /^Manage Group/ }).click();
}

/**
 * A new Admin, who ends on the dashboard. Only the first one can be set up without an invitation,
 * and the tests that know their app's secret run in another process. So this one's invitation is put
 * into the database. Returns what the app needs for more codes.
 */
export async function setUpAnAdmin(page: Page) {
  const id = randomUUID();
  const token = rememberPrivate(randomBytes(32).toString('base64url'));
  const email = rememberPrivate(`${id}@example.com`);
  const hash = createHash('sha256').update(token).digest('hex');
  runSql(`INSERT INTO ncm.admin_account (id, email) VALUES ('${id}', '${email}');
    INSERT INTO ncm.one_use_link (token_hash, purpose, holder, expires_at)
    VALUES ('${hash}', 'ADMIN_INVITATION', 'admin:${id}', now() + interval '1 hour');`);
  await waitForLoginLimit();
  await page.goto(`/admin/invitation#${token}`);
  await choosePassword(page, newPassword(), 'Continue');
  await page.getByLabel('First name').fill('Made-up');
  await page.getByLabel('Last name').fill('Admin');
  const secret = await readSecret(page);
  await enterCode(page, 'Code from your app', totpCode(secret), 'Finish setup');
  await page.getByRole('button', { name: 'I saved these codes' }).click();
  await expect(page).toHaveURL('/admin');
  await rememberCookies(page);
  return secret;
}
