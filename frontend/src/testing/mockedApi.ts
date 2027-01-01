import { vi } from 'vitest';
import { getSession, type SessionResponse } from '../api';

/** A successful answer of the generated client. For tests that mock `src/api`. */
export function answer<Data>(data: Data) {
  return { data, request: new Request('https://ncm.test'), response: new Response() };
}

export function visitorIs(
  visitor: SessionResponse['visitor'],
  owedStep: SessionResponse['owedStep'] = 'NONE',
  secondStepMethods: SessionResponse['secondStepMethods'] = [],
  areEmailCodesBlocked = false,
  stationCallsign?: string,
) {
  vi.mocked(getSession).mockResolvedValue(
    answer({ visitor, owedStep, secondStepMethods, areEmailCodesBlocked, stationCallsign }),
  );
}

/** The session of an Admin who acts as this User (spec A2.7 AC10). */
export function adminActsAs(userEmail: string) {
  vi.mocked(getSession).mockResolvedValue(
    answer({
      visitor: 'USER',
      owedStep: 'NONE',
      secondStepMethods: [],
      areEmailCodesBlocked: false,
      impersonation: { userEmail, secondsLeft: 1_800 },
    }),
  );
}
