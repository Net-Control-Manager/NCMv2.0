import { useState } from 'react';
import { readProblem } from '../../../lib/problem';

/**
 * For actions that need a code from the last 10 minutes (spec A2.1 AC17). `runWithRecentCode` runs
 * the action. If a code is missing, it waits until `answerCodeRequest` tells whether one was
 * entered, and then runs the action again. It returns false if no code was entered.
 */
export function useRecentCode() {
  const [codeRequest, setCodeRequest] = useState<{ answer: (isEntered: boolean) => void }>();

  function requestCode() {
    return new Promise<boolean>((resolve) => {
      setCodeRequest({ answer: resolve });
    });
  }

  async function runWithRecentCode(action: () => Promise<unknown>) {
    try {
      await action();
    } catch (error) {
      if (readProblem(error)?.code !== 'RECENT_CODE_REQUIRED') throw error;
      if (!(await requestCode())) return false;
      await action();
    }
    return true;
  }

  function answerCodeRequest(isEntered: boolean) {
    codeRequest?.answer(isEntered);
    setCodeRequest(undefined);
  }

  return { isCodeRequested: !!codeRequest, answerCodeRequest, runWithRecentCode };
}
