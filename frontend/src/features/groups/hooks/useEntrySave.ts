import { type QueryKey, useQueryClient } from '@tanstack/react-query';
import { useState } from 'react';
import { useGroupChange } from '../../../hooks/useGroupChange';
import { explainConflict, isConflict, readProblem } from '../../../lib/problem';
import type { SavedEntry } from '../savedEntry';

interface EntrySaveOptions<Entry extends SavedEntry, Values> {
  /** What kind of entry it is, such as "Roll Call". */
  kindName: string;
  /** The one to change, as the visitor saw it. Without it, a new one is created. */
  entry: Entry | undefined;
  /** Of the complete list. Keep it loaded, so that after a conflict it has what is saved now. */
  listKey: QueryKey;
  /** Creates one if there is no `base`, otherwise changes that one. */
  send: (values: Values, base: Entry | undefined) => Promise<Entry>;
  /** What saving again would replace, as a sentence. */
  describeSaved: (saved: Entry) => string;
}

/** Saves one entry of a Group. If someone else changed it first, everything typed stays. */
export function useEntrySave<Entry extends SavedEntry, Values>({
  kindName,
  entry,
  listKey,
  send,
  describeSaved,
}: EntrySaveOptions<Entry, Values>) {
  const queryClient = useQueryClient();
  /** The one that the typed values are based on. */
  const [base, setBase] = useState(entry);
  const [savedByOther, setSavedByOther] = useState<Entry>();
  const { mutateAsync } = useGroupChange((values: Values) => send(values, base));

  async function save(values: Values) {
    try {
      return await mutateAsync(values);
    } catch (error) {
      throw explainRefusal(error);
    }
  }

  /** Saving again then replaces what the visitor was told about. */
  function explainRefusal(error: unknown) {
    const latest = queryClient.getQueryData<Entry[]>(listKey);
    if (!base || !latest || !readProblem(error)) return error;
    const saved = latest.find(({ id }) => id === base.id);
    if (!saved) {
      setBase(undefined);
      setSavedByOther(undefined);
      return {
        ...readProblem(error),
        detail: `Another manager deleted this ${kindName}. Save again to create it anew with what you have here.`,
      };
    }
    if (isConflict(error)) {
      setBase(saved);
      setSavedByOther(saved);
    }
    return explainConflict(
      error,
      `Another manager changed this ${kindName} first. ${describeSaved(saved)} Save again to replace it with yours.`,
    );
  }

  return {
    save,
    isNew: !base,
    /** What another manager saved meanwhile. */
    savedByOther,
  };
}
