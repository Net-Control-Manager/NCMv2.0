import { expect, test } from 'vitest';
import { looksLikeACallsign } from './callsigns';

test.each(['W1AW', 'n0abc', ' KD0ABC ', 'VE3ABC', '2E0ABC', '9A1AA', 'WRAA001', 'KAA1234'])(
  'A32_AC6_%s looks like a callsign',
  (callsign) => {
    expect(looksLikeACallsign(callsign)).toBe(true);
  },
);

test.each(['Omaha Net', 'SKYWARN', 'W1', '12345', 'W1AW/M', 'N0ABCDE'])(
  'A32_AC6_%s has an unusual form',
  (callsign) => {
    expect(looksLikeACallsign(callsign)).toBe(false);
  },
);
