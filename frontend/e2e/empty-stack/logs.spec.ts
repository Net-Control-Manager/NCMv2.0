import { randomUUID } from 'node:crypto';
import { expect, test } from '@playwright/test';
import { readPrivateValues } from './privateValues';
import { readLogs, runSql } from './stack';

/** As typed, and as a form sends it. Not as a part of a longer word or number. */
function isIn(logs: string, value: string) {
  return [value, encodeURIComponent(value)].some((text) =>
    new RegExp(`(?<![A-Za-z0-9])${text.replaceAll(/\W/g, '\\$&')}(?![A-Za-z0-9])`).test(logs),
  );
}

/** Runs after all other tests of this stack, and checks everything they used. */
test('A21_AC21_theLogsHoldNoPasswordCodeTokenEmailAddressOrPhoneNumber', () => {
  const logs = readLogs();
  const values = readPrivateValues();

  // Each container did write its log, and the search finds what is there.
  for (const line of ['POST /api/v1/login', 'Created the first Admin', 'ready to accept']) {
    expect(isIn(logs, line), line).toBe(true);
  }
  expect(values.length).toBeGreaterThan(100);
  expect(values.filter((value) => isIn(logs, value))).toEqual([]);
});

/** Every Admin can read these tables. The subject of the other errors is a callsign, on purpose. */
test('A27_AC21_theSystemLogAndTheErrorsHoldNoneOfTheseEither', () => {
  const lines = runSql(`
    SELECT source, text FROM ncm.system_log;
    SELECT detail FROM ncm.system_error;
    SELECT subject FROM ncm.system_error WHERE kind IN ('EMAIL_FAILED', 'UNEXPECTED_ERROR');`);

  expect(lines).toContain('Created the first Admin');
  expect(lines).toContain('made-up-template');
  expect(readPrivateValues().filter((value) => isIn(lines, value))).toEqual([]);
});

test('A21_AC21_aDatabaseErrorDoesNotQuoteTheRow', () => {
  const email = `${randomUUID()}@example.com`;
  const addUser = `INSERT INTO ncm.user_account (id, email, password_hash)
    VALUES (gen_random_uuid(), '${email}', 'none');`;

  runSql(addUser + addUser);

  const logs = readLogs();
  expect(logs).toContain('violates unique constraint "user_account_email_key"');
  expect(logs.split('\n').filter((line) => line.includes(email))).toEqual([]);
});
