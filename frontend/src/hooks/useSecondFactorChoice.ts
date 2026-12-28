import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { sendLoginCode, type SessionResponse } from '../api';
import { useSession } from './useSession';

type Method = SessionResponse['secondStepMethods'][number];

/**
 * The second-step methods this account has, and the one in use. Choosing email sends a code, each
 * time. So email is never chosen for the visitor, also not if it is the only method.
 */
export function useSecondFactorChoice() {
  const { data: session } = useSession();
  const [chosenMethod, setChosenMethod] = useState<Method>();
  const [sentCodes, setSentCodes] = useState(0);
  const {
    mutate: sendCode,
    isPending: isSending,
    error: sendError,
  } = useMutation({
    mutationFn: () => sendLoginCode(),
    onSuccess: () => {
      setChosenMethod('EMAIL');
      setSentCodes((count) => count + 1);
    },
  });

  const methods = session?.secondStepMethods ?? [];
  return {
    methods,
    method: chosenMethod ?? methods.find((method) => method !== 'EMAIL'),
    chooseMethod: (method: Method) => {
      if (method === 'EMAIL') sendCode();
      else setChosenMethod(method);
    },
    isSending,
    sendError,
    sentCodes,
  };
}
