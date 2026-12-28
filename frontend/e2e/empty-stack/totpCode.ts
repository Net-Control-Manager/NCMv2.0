import { createHmac } from 'node:crypto';
import type { Page } from '@playwright/test';
import { rememberPrivate } from './privateValues';

const ALPHABET = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ234567';
const STEP_MS = 30_000;

/** What an authenticator app shows for this secret (RFC 6238), now or a number of steps later. */
export function totpCode(secret: string, stepsLater = 0) {
  const step = Buffer.alloc(8);
  step.writeBigUInt64BE(BigInt(Math.floor(Date.now() / STEP_MS) + stepsLater));
  const hash = createHmac('sha1', decodeBase32(secret)).update(step).digest();
  const offset = hash.readUInt8(hash.length - 1) & 0xf;
  const number = (hash.readUInt32BE(offset) & 0x7fffffff) % 1_000_000;
  return rememberPrivate(number.toString().padStart(6, '0'));
}

/** The secret that a setup page shows as text below its QR code. */
export async function readSecret(page: Page) {
  const secret = await page.getByText(/^([A-Z2-7]{4} ){7}[A-Z2-7]{4}$/).textContent();
  return rememberPrivate(secret?.replaceAll(' ', '') ?? '');
}

function decodeBase32(text: string) {
  const bits = Array.from(text, (letter) =>
    ALPHABET.indexOf(letter).toString(2).padStart(5, '0'),
  ).join('');
  return Buffer.from((bits.match(/.{8}/g) ?? []).map((byte) => parseInt(byte, 2)));
}
