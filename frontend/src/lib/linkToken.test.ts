import { afterEach, expect, test } from 'vitest';
import { forgetLinkToken, readLinkToken, takeLinkTokenFromAddress } from './linkToken';

const HISTORY_STATE = { key: 'of the router' };

function openAddress(address: string) {
  window.history.replaceState(HISTORY_STATE, '', address);
  takeLinkTokenFromAddress();
}

const address = () => window.location.href.replace(window.location.origin, '');

afterEach(() => {
  forgetLinkToken();
  window.history.replaceState(null, '', '/');
});

test.each([
  '/signup/confirm',
  '/signup/confirm?signin',
  '/password-reset/confirm',
  '/account/confirm-email',
  '/admin/invitation',
  '/admin/confirm-email',
])('A2B1_AC6_theSecretIsTakenOutOf %s', (page) => {
  const entries = window.history.length;

  openAddress(`${page}#the-secret`);

  expect(readLinkToken()).toBe('the-secret');
  expect(address()).toBe(page);
  expect(window.history.length).toBe(entries);
  expect(window.history.state).toEqual(HISTORY_STATE);
  expect([localStorage.length, sessionStorage.length]).toEqual([0, 0]);
});

test.each(['/nets/sample?announce#timeline', '/login#the-secret', '/signup/confirm'])(
  'A2B1_AC6_theAddress "%s" stays as it is',
  (page) => {
    openAddress(page);

    expect(readLinkToken()).toBe('');
    expect(address()).toBe(page);
  },
);
