import { useRef, useState } from 'react';
import { readProblem } from '../lib/problem';

/** What the API still wants to see, by its error code. Without 2FA, it is the password. */
const PROOFS = { RECENT_CODE_REQUIRED: 'CODE', RECENT_PASSWORD_REQUIRED: 'PASSWORD' } as const;

export type LoginProof = (typeof PROOFS)[keyof typeof PROOFS];

/**
 * For actions that need a login confirmed in the last 10 minutes (specs A2.1 AC17, A2.2 AC17).
 * `runWithRecentLogin` runs the action. If the confirmation is missing, it waits for the answer of
 * the `RecentLoginDialog` that gets `recentLoginDialog`, and then runs the action again. It returns
 * the action's result, or undefined if the visitor closed the dialog. One answer counts for all
 * actions that wait for it.
 */
export function useRecentLogin() {
  const [requestedProof, setRequestedProof] = useState<LoginProof>();
  // Not a state: an action can start to wait while the dialog checks a code. It counts then too.
  const waiting = useRef<((isGiven: boolean) => void)[]>([]);

  function requestProof(proof: LoginProof) {
    setRequestedProof((current) => current ?? proof);
    return new Promise<boolean>((resolve) => {
      waiting.current.push(resolve);
    });
  }

  async function runWithRecentLogin<Result extends object>(action: () => Promise<Result>) {
    try {
      return await action();
    } catch (error) {
      const proof = missingProof(error);
      if (!proof) throw error;
      return (await requestProof(proof)) ? action() : undefined;
    }
  }

  function answerRequest(isGiven: boolean) {
    const answered = waiting.current;
    waiting.current = [];
    setRequestedProof(undefined);
    for (const answer of answered) answer(isGiven);
  }

  return {
    runWithRecentLogin,
    recentLoginDialog: { requestedProof, onAnswer: answerRequest },
  };
}

function missingProof(error: unknown): LoginProof | undefined {
  const code = readProblem(error)?.code;
  return Object.entries(PROOFS).find(([requiredCode]) => requiredCode === code)?.[1];
}
