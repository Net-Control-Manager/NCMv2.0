import { randomBytes, randomInt, randomUUID } from 'node:crypto';
import { setTimeout as wait } from 'node:timers/promises';
import { expect, type Page } from '@playwright/test';
import { Inbox } from './inbox';
import { rememberCookies, rememberPrivate } from './privateValues';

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
