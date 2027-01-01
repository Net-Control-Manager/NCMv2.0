import { expect, test } from 'vitest';
import { isOwnCallsign } from './closeNetRule';

test.each(['N0AAA', 'n0aaa', '  N0aaa '])('AC12_theOwnCallsign "%s" confirms', (typed) => {
  expect(isOwnCallsign(typed, 'N0AAA')).toBe(true);
});

test.each(['', '  ', 'N0AA', 'N0AAAA', 'N0 AAA', 'N0BBB'])(
  'AC12_theText "%s" does not confirm',
  (typed) => {
    expect(isOwnCallsign(typed, 'N0AAA')).toBe(false);
  },
);

test('AC12_someoneWithoutACallsignCannotConfirm', () => {
  expect(isOwnCallsign('', '')).toBe(false);
});
