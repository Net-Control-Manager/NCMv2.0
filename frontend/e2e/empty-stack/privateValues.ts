import { appendFileSync, mkdirSync, readFileSync, rmSync } from 'node:fs';
import { join } from 'node:path';
import type { Page } from '@playwright/test';

/** A file, because the tests don't all run in the same process. Git ignores this folder. */
const FOLDER = join(import.meta.dirname, '../../test-results');
const FILE = join(FOLDER, 'private-values.txt');

/**
 * Remembers a password, code, token, email address or phone number that a test uses, and returns
 * it. `logs.spec.ts` then looks for all of them in the logs (spec A2.1 AC21).
 */
export function rememberPrivate(value: string) {
  mkdirSync(FOLDER, { recursive: true });
  appendFileSync(FILE, `${value}\n`);
  return value;
}

/** The session and CSRF tokens. The cookie holds the session's ID in base64. */
export async function rememberCookies(page: Page) {
  for (const { name, value } of await page.context().cookies()) {
    rememberPrivate(value);
    if (name === '__Host-NCM-SESSION') rememberPrivate(atob(value));
  }
}

export function readPrivateValues() {
  return [...new Set(readFileSync(FILE, 'utf8').split('\n').filter(Boolean))];
}

export function forgetPrivateValues() {
  rmSync(FILE, { force: true });
}
