import { useRef, useState } from 'react';
import { useGroupChange } from '../../../hooks/useGroupChange';

/**
 * Removes one entry of a list of a Group after a question. The answer counts for the entry as it
 * was when the question opened, so a change that someone else made meanwhile isn't lost.
 *
 * @param remove returns what was done, such as "… is deleted."
 */
export function useAskedRemoval<Entry>(remove: (entry: Entry) => Promise<string>) {
  const { mutate, reset, data, error, isPending } = useGroupChange(remove);
  const [asked, setAsked] = useState<Entry>();
  const outcomeRef = useRef<HTMLDivElement>(null);

  function closeQuestion() {
    setAsked(undefined);
  }

  function confirm() {
    closeQuestion();
    // The button that had the focus is gone with its row.
    if (asked) mutate(asked, { onSettled: () => outcomeRef.current?.focus() });
  }

  return {
    asked,
    /** Opens the question. */
    ask: setAsked,
    isPending,
    /** Forgets what became of the last one, before there is newer news. */
    forgetOutcome: reset,
    outcome: { ref: outcomeRef, error, children: data },
    /** For a `ConfirmDialog`. */
    question: { isOpen: !!asked, onClose: closeQuestion, onConfirm: confirm },
  };
}
