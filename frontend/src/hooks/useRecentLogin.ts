import { useState } from 'react';
import { readProblem } from '../lib/problem';

/** What the API still wants to see, by its error code. Without 2FA, it is the password. */
const PROOFS = { RECENT_CODE_REQUIRED: 'CODE', RECENT_PASSWORD_REQUIRED: 'PASSWORD' } as const;

export type LoginProof = (typeof PROOFS)[keyof typeof PROOFS];

interface ProofRequest {
  proof: LoginProof;
  answer: (isGiven: boolean) => void;
}

/**
 * For actions that need a login confirmed in the last 10 minutes (specs A2.1 AC17, A2.2 AC17).
 * `runWithRecentLogin` runs the action. If the confirmation is missing, it waits for the answer of
 * the `RecentLoginDialog` that gets `recentLoginDialog`, and then runs the action again. It returns
 * the action's result, or undefined if the visitor closed the dialog.
 */
export function useRecentLogin() {
  const [request, setRequest] = useState<ProofRequest>();

  function requestProof(proof: LoginProof) {
    return new Promise<boolean>((resolve) => {
      setRequest({ proof, answer: resolve });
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
    request?.answer(isGiven);
    setRequest(undefined);
  }

  return {
    runWithRecentLogin,
    recentLoginDialog: { requestedProof: request?.proof, onAnswer: answerRequest },
  };
}

function missingProof(error: unknown): LoginProof | undefined {
  const code = readProblem(error)?.code;
  return Object.entries(PROOFS).find(([requiredCode]) => requiredCode === code)?.[1];
}
